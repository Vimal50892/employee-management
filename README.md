# Employee Management System

[![CI](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml)

Manage employees, departments and project assignments in a browser or through a REST API. When you create an employee, a second Spring Boot service records a welcome message asynchronously. It logs the message without sending email.

## Contents

- [Quick start](#run-locally-with-docker-compose) · [Architecture and technology](#architecture-and-technology) · [Project structure](#project-structure)
- [Configuration](#configuration) · [Develop with Java 25](#develop-with-java-25)
- [Authentication and permissions](#authentication-and-permissions) · [CORS](#cors)
- [API reference](#api-reference) · [Employees](#employees) · [Departments](#departments) · [Projects](#projects) · [Notifications](#notifications)
- [Validation and errors](#validation-and-errors) · [Auditing and optimistic locking](#auditing-and-optimistic-locking)
- [Redis caching](#redis-caching) · [RabbitMQ delivery](#rabbitmq-delivery)
- [Testing and CI](#testing-and-ci) · [Troubleshooting and shutdown](#troubleshooting-and-shutdown)

## Run locally with Docker Compose

You need Docker with Compose, OpenSSL and a Bash-compatible shell. Run the commands from the repository root. Docker builds both services with Java 25.

### 1. Set up credentials

Keep any existing `.env`. Otherwise, copy [the template](.env.example) and generate a JWT signing key.

```bash
cp -n .env.example .env
openssl rand -base64 32
```

Replace the placeholders in `.env`. Keep the supplied database URLs and service hostnames.

| Variable | Local setting |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` for the walkthrough below |
| `JWT_SECRET` | Paste the OpenSSL output |
| `DB_USERNAME`, `DB_PASSWORD` | Choose a PostgreSQL username and password |
| `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD` | Choose a RabbitMQ username and password |

### 2. Connect both services to RabbitMQ

Save the following as `compose.local.yaml` in the repository root. The [base Compose file](docker-compose.yaml) passes only the broker password to the applications. The notification service also needs Spring's RabbitMQ environment names. This override supplies those settings and points the employee service's `dev` profile at the container database and generated signing key.

```yaml
services:
  employee-service:
    environment:
      SPRING_DATASOURCE_URL: ${ES_DB_URL}
      SPRING_DATASOURCE_USERNAME: ${DB_USERNAME}
      SPRING_DATASOURCE_PASSWORD: ${DB_PASSWORD}
      APP_JWT_SECRET: ${JWT_SECRET}
      RABBITMQ_USERNAME: ${RABBITMQ_USERNAME}
  notification-service:
    environment:
      SPRING_RABBITMQ_HOST: rabbitmq
      SPRING_RABBITMQ_USERNAME: ${RABBITMQ_USERNAME}
      SPRING_RABBITMQ_PASSWORD: ${RABBITMQ_PASSWORD}
```

### 3. Start and check the stack

```bash
export COMPOSE_FILE=docker-compose.yaml:compose.local.yaml
docker compose config --quiet
docker compose up --build -d
docker compose ps -a
```

Keep using the same shell so Compose picks up both files. On first startup, PostgreSQL creates `employee_management` and runs [init.sql](docker/postgres/init.sql) to create `notifications`. Each service runs Flyway migrations against its own database.

Wait for both health checks to report `UP` before creating employees.

```bash
curl -fsS http://localhost:8082/actuator/health
curl -fsS http://localhost:8080/actuator/health
```

### 4. Create your first employee

1. Open the [login page](http://localhost:8080/login.html) and sign in with `admin` / `admin123` on a fresh development database.
2. Create a department such as Engineering. Optionally create a project to assign.
3. Create an employee in that department using a unique email address.
4. Open [notification history](http://localhost:8082/api/notifications) and look for a welcome message with the employee's ID. Refresh after a moment if needed.

**Use the development account only on an isolated local stack.** The `dev` profile creates it if the username is available. Switching to `prod` skips account creation but leaves existing accounts in PostgreSQL. **Create account** always registers a regular `USER`.

## Architecture and technology

```mermaid
flowchart LR
    C[Browser or API client] -->|HTTP 8080| E[Employee service]
    E --> ED[(employee_management)]
    E -->|Department lookups| R[(Redis)]
    E -->|employee.created| Q[RabbitMQ]
    Q -->|Consume| N[Notification service]
    Q -->|Rejected after retries| D[Dead-letter queue]
    N --> ND[(notifications)]
    C -->|HTTP 8082| N
    subgraph PostgreSQL
        ED
        ND
    end
```

Each employee belongs to one department and can join multiple projects. Login accounts are separate from employee records. Registration grants access to the application. Creating an employee triggers the welcome workflow.

| Component | Implementation | Local access |
| --- | --- | --- |
| [Employee service](employee-service/pom.xml) | Java 25, Spring Boot 4.2.0, Spring Security, JWT, Spring Data JPA, springdoc | [Web UI](http://localhost:8080/login.html) · [Swagger](http://localhost:8080/swagger-ui/index.html) |
| [Notification service](notification-service/pom.xml) | Java 25, Spring Boot 4.2.1, Spring AMQP, Spring Data JPA | [History](http://localhost:8082/api/notifications) |
| Database | PostgreSQL 18.6, Flyway migrations per service, Hibernate schema validation | `localhost:5433` |
| Cache | Redis 7, Spring Cache | `localhost:6379` |
| Messaging | RabbitMQ 4 with management UI | AMQP on `localhost:5672` · [Console](http://localhost:15672) |
| Build | Maven wrappers, Docker Compose, GitHub Actions | JDK 25 for host builds |

## Project structure

```text
employee-service/
  src/main/java/com/vvdn/ems/           Controllers, security, services and event publisher
  src/main/resources/static/            Browser UI, JavaScript and CSS
  src/main/resources/db/migration/      Employee, organization, user and audit schemas
  src/test/                             Access, workflow, caching and token tests
notification-service/
  src/main/java/com/vvdn/notification/  RabbitMQ listener, welcome messages and history API
  src/main/resources/db/migration/      Notification schema and uniqueness constraint
  src/test/                             History, duplicate delivery and dead-letter tests
docker/postgres/init.sql                Creates the second database on first initialization
docker-compose.yaml                     Both services and shared infrastructure
.env.example                            Root configuration template
.github/workflows/ci.yml                Verification and image builds
```

## Configuration

Compose reads the root `.env` for substitution. The table describes the [base file](docker-compose.yaml) together with the local override from the quick start. Keep credentials out of Git.

| Root variable | Compose value | Where it goes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `dev` or `prod` | Employee profile. Only `dev` seeds an administrator. |
| `JWT_SECRET` | Base64 key from `openssl rand -base64 32` | JWT signing via `JWT_SECRET` in prod or `APP_JWT_SECRET` in the override |
| `DB_USERNAME`, `DB_PASSWORD` | Shared PostgreSQL credentials | PostgreSQL initialization, employee `PSQL_DB_USERNAME` and `PSQL_DB_PASSWORD`, notification `DB_USERNAME` and `DB_PASSWORD` |
| `ES_DB_URL` | `jdbc:postgresql://db:5432/employee_management` | Employee `PSQL_DB_URL` and the override's `SPRING_DATASOURCE_URL` |
| `NS_DB_URL` | `jdbc:postgresql://db:5432/notifications` | Notification `DB_URL` |
| `REDIS_HOST` | `redis` | Employee cache, port 6379 |
| `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD` | Shared broker credentials | Broker default user, employee `RABBITMQ_*` and notification `SPRING_RABBITMQ_*` |
| `NOTIFICATION_URL` | `http://notification-service:8082` | Base URL for the HTTP client. Employee creation uses RabbitMQ. |

Compose sets `RABBITMQ_HOST` to `rabbitmq` for the employee service. The override sets `SPRING_RABBITMQ_HOST` for the notification service. Both use port 5672.

The employee service defaults to [dev](employee-service/src/main/resources/application-dev.yml), which includes local database and signing defaults. The override replaces them with the root settings. The [prod profile](employee-service/src/main/resources/application-prod.yml) reads database and JWT values from the environment. Keep this walkthrough on a private development machine because Compose publishes infrastructure ports and the notification API accepts anonymous requests.

## Develop with Java 25

First configure the root `.env` as described in [the quick start](#run-locally-with-docker-compose). If the full stack is running, stop the application containers with `docker compose stop employee-service notification-service`. Start only the dependencies with `docker compose up -d db redis rabbitmq`. Use the included Maven wrappers and JDK 25.

In each terminal, export the settings below from the repository root. Replace the placeholders with the values from the root `.env`. These host connections use PostgreSQL's published port 5433 and the default localhost addresses for Redis and RabbitMQ.

```bash
export DB_USERNAME='<DB_USERNAME>' DB_PASSWORD='<DB_PASSWORD>'
export DB_URL=jdbc:postgresql://localhost:5433/notifications
export SPRING_PROFILES_ACTIVE=dev
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/employee_management
export SPRING_DATASOURCE_USERNAME="$DB_USERNAME" SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"
export APP_JWT_SECRET='<JWT_SECRET>'
export RABBITMQ_USERNAME='<RABBITMQ_USERNAME>' RABBITMQ_PASSWORD='<RABBITMQ_PASSWORD>'
export SPRING_RABBITMQ_USERNAME="$RABBITMQ_USERNAME" SPRING_RABBITMQ_PASSWORD="$RABBITMQ_PASSWORD"
```

Run each command in a separate terminal from the repository root. Start the notification service first so it can declare the queue.

```bash
(cd notification-service && ./mvnw spring-boot:run)
(cd employee-service && ./mvnw spring-boot:run)
```

## Authentication and permissions

The employee service issues JWTs valid for one hour. Send `Authorization: Bearer <token>` on protected requests. Missing or invalid credentials return `401` on protected routes. A signed-in user without the required role receives `403`.

| Operation | Public | USER | ADMIN |
| --- | :---: | :---: | :---: |
| Register, sign in, open the UI, Swagger, OpenAPI or health endpoint | Yes | Yes | Yes |
| Read employees, departments and projects | — | Yes | Yes |
| Create or edit employees, assign or remove projects | — | Yes | Yes |
| Delete employees | — | — | Yes |
| Create, edit or delete departments and projects | — | — | Yes |

### Account endpoints

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register a `USER`. Returns `201 Created` |
| `POST` | `/api/auth/login` | Authenticate and return a JWT, username, and role |

Both endpoints accept `{"username":"...","password":"..."}`. Neither field can be blank. Duplicate usernames return `409 Conflict`. Invalid credentials return `401 Unauthorized`.

<details>
<summary>Register, sign in and call a protected endpoint</summary>

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'
```

Log in to receive a signed JWT.

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'
```

Copy the `token` value from the login response.

```json
{
  "token": "<jwt>",
  "username": "asha",
  "role": "USER"
}
```

Pass the token as a bearer token on protected requests.

```bash
curl http://localhost:8080/api/employees \
  -H 'Authorization: Bearer <jwt>'
```

</details>

## CORS

The employee service accepts cross-origin requests to `/api/**` from `http://localhost:5500`, `http://127.0.0.1:5500`, and `http://localhost:5173`. Allowed methods are `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS`. All request headers are allowed.

## API reference

Use [Swagger UI](http://localhost:8080/swagger-ui/index.html) to try the employee API or import the [OpenAPI JSON](http://localhost:8080/v3/api-docs). The examples use port 8080 except for [notifications](#notifications) on 8082. Substitute IDs and versions from your own responses.

### Employees

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees, with optional filters and pagination |
| `GET` | `/api/employees/{id}` | Fetch one employee |
| `POST` | `/api/employees` | Create an employee. Returns `201 Created` |
| `PUT` | `/api/employees/{id}` | Replace employee details |
| `DELETE` | `/api/employees/{id}` | Delete an employee. Admin only, returns `204 No Content` |
| `GET` | `/api/employees/salary?salary={amount}` | Find employees with exactly the given salary |
| `GET` | `/api/employees/salaryMin?minSalary={amount}` | Find employees earning more than the given amount |
| `GET` | `/api/employees/salaryMax?maxSalary={amount}` | Find employees earning less than the given amount |
| `GET` | `/api/employees/salaryRange?minSalary={amount}&maxSalary={amount}` | Find employees in the inclusive salary range |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign an existing project. Returns the updated employee |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove a project assignment and return the updated employee |

Name and email are required. Email must be valid and unique. Department ID and salary are required and must be nonnegative. The department must exist. Each supplied project ID must be positive and refer to an existing project. Employee responses include `createdAt`, `createdBy`, `updatedAt`, and `updatedBy` alongside `id`, `name`, `departmentId`, `departmentName`, `email`, `projectNames`, `projectIds`, `salary`, and `version`.

Use these parameters to filter and page through `GET /api/employees`.

| Parameter | Meaning | Default |
| --- | --- | --- |
| `name` | Case-insensitive partial name match | No filter |
| `departmentId` | Exact department ID | No filter |
| `page` | Zero-based page number | `0` |
| `size` | Page size | `10` |
| `sort` | Property and direction, such as `name,asc` | `name,asc` |

The paginated response contains `content`, `page`, `size`, `totalElements`, `totalPages`, and `last`. Salary search endpoints return a list and use strict `>` and `<` comparisons for minimum and maximum searches. The salary range includes both bounds. All salary search parameters are optional in the current API. Searches with no matches return `200 OK` and `[]`.

For `projectIds`, omission or `null` creates an employee without assignments and preserves existing assignments on update. Pass `[]` to clear assignments or supply the complete replacement list.

<details>
<summary>Create an employee and inspect the 201 response</summary>

Use an existing department and projects. Omit `projectIds` if you have no projects yet.

```http
POST /api/employees HTTP/1.1
Authorization: Bearer <token>
Content-Type: application/json

{"name":"Asha Nair","email":"asha.nair@example.com","departmentId":1,"salary":85000,"projectIds":[2]}
```

Example response

```json
{
  "id": 7,
  "name": "Asha Nair",
  "departmentId": 1,
  "departmentName": "Engineering",
  "email": "asha.nair@example.com",
  "projectNames": ["Payroll"],
  "salary": 85000,
  "projectIds": [2],
  "version": 0,
  "createdAt": "2026-01-15T10:00:00Z",
  "createdBy": "admin",
  "updatedAt": "2026-01-15T10:00:00Z",
  "updatedBy": "admin"
}
```

</details>

<details>
<summary>Filter a page, search salaries and change an assignment</summary>

```bash
api=http://localhost:8080/api
auth='Authorization: Bearer <token>'
curl -fsS -H "$auth" "$api/employees?name=ash&departmentId=1&page=0&size=10&sort=name,asc"
curl -fsS -H "$auth" "$api/employees/salaryRange?minSalary=70000&maxSalary=90000"
curl -fsS -H "$auth" -X POST "$api/employees/7/projects/3"
curl -fsS -H "$auth" -X DELETE "$api/employees/7/projects/3"
```

Both assignment calls return the updated employee. Use the latest version when editing that employee.

</details>

### Departments

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/departments` | List departments |
| `GET` | `/api/departments/{id}` | Fetch a department by ID |
| `GET` | `/api/departments/name/{name}` | Fetch a department by exact name |
| `GET` | `/api/departments/{id}/employees` | List employees assigned to a department |
| `POST` | `/api/departments` | Create a department. Returns `201 Created` |
| `PUT` | `/api/departments/{id}` | Rename a department |
| `DELETE` | `/api/departments/{id}` | Delete a department. Admin only, returns `204 No Content` |

Admins can create with `{"name":"Engineering"}`. To update a record at version 2, send `{"name":"Engineering","version":2}`. The name is required, cannot be blank, and must be unique. A department cannot be deleted while employees are assigned to it.

<details>
<summary>Create a department as an administrator</summary>

```http
POST /api/departments HTTP/1.1
Authorization: Bearer <token>
Content-Type: application/json

{"name":"Engineering"}
```

Example `201 Created` response

```json
{"id":1,"name":"Engineering","version":0}
```

</details>

### Projects

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/projects` | List projects |
| `GET` | `/api/projects/{id}` | Fetch a project by ID |
| `POST` | `/api/projects` | Create a project. Returns `201 Created` |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project. Admin only, returns `204 No Content` |

Admins can create with `{"name":"Payroll Modernization"}`. To update a record at version 2, send `{"name":"Payroll Modernization","version":2}`. A project name is required and cannot be blank. A project cannot be deleted while employees are assigned to it.

<details>
<summary>Create a project as an administrator</summary>

```http
POST /api/projects HTTP/1.1
Authorization: Bearer <token>
Content-Type: application/json

{"name":"Payroll"}
```

Example `201 Created` response

```json
{"id":1,"name":"Payroll","version":0}
```

</details>

### Notifications

The notification API on port 8082 has no authentication. Keep it private because responses include recipient addresses.

| Request | Result |
| --- | --- |
| `GET /api/notifications` | Latest 50 messages, newest first |
| `GET /api/notifications?employeeId=1` | History for one employee |
| `POST /api/notifications/welcome` | Directly records a message using `employeeId`, `name` and `email`, bypassing the listener's duplicate check |

<details>
<summary>Record a welcome message directly and read its history</summary>

Use an employee ID without an existing welcome. Direct calls still obey the database uniqueness constraint. Supply a non-null ID, a nonblank name and a valid email address.

```bash
curl -fsS http://localhost:8082/api/notifications/welcome \
  -H 'Content-Type: application/json' \
  -d '{"employeeId":8,"name":"Sam Lee","email":"sam@example.com"}'

curl -fsS 'http://localhost:8082/api/notifications?employeeId=8'
```

Example history response

```json
[
  {
    "id": 12,
    "employeeId": 8,
    "recipient": "sam@example.com",
    "message": "Welcome to the company, Sam Lee!",
    "createdAt": "2026-01-15T10:05:00Z"
  }
]
```

</details>

## Validation and errors

These status codes describe the employee service. The notification service handles errors separately.

| Status | Meaning |
| --- | --- |
| `200 OK` | Successful read, update, assignment, or removal. Empty list results are `[]` |
| `201 Created` | Successful registration or resource creation |
| `204 No Content` | Successful deletion |
| `400 Bad Request` | Validation failure, malformed JSON, invalid parameter, or disallowed operation (such as deleting an in-use department/project) |
| `401 Unauthorized` | Protected route without valid authentication, or invalid login credentials |
| `403 Forbidden` | Authenticated user lacks permission |
| `404 Not Found` | Requested employee, department, or project does not exist, or URL is invalid |
| `409 Conflict` | Stale version or duplicate username, employee email, or department name |
| `500 Internal Server Error` | Unexpected server error |

Application error bodies contain `timeStamp`, `status`, `error`, `message`, and `path`. Validation errors may also include `fieldErrors`, mapping field names to validation messages. Security failures raised before controller handling may use Spring Security's error response instead.

<details>
<summary>Example validation failure for a negative salary</summary>

```json
{
  "timeStamp": "2026-01-15T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/employees",
  "fieldErrors": {"salary": "Salary cannot be negative"}
}
```

</details>

## Auditing and optimistic locking

Employee, department, and project responses include a numeric `version`. Omit it on creation. For a `PUT`, send the version you read when you started editing. Use the version in the successful response for your next edit.

A missing, null, or negative version on PUT returns `400 Bad Request`. A stale version returns `409 Conflict`. Fetch the current record, review the changes, and reapply your edits before retrying. Project assignment and removal still take no request body and return the employee’s current version.

Flyway V3 adds creation and modification timestamps, usernames, and a version to these three tables. Existing rows start at version 0 with the migration time and `SYSTEM` as the recorded actor. Spring Data JPA records the authenticated username for new writes and falls back to `SYSTEM` when no authenticated user is available. These columns retain creation and latest modification details only.

<details>
<summary>Rename a department using its current version</summary>

For example, if `GET /api/departments/1` returns `{"id":1,"name":"Sales","version":3}`, rename the department with this request.

```http
PUT /api/departments/1
Content-Type: application/json
Authorization: Bearer <token>

{"name":"Regional Sales","version":3}
```

</details>

## Redis caching

The [department service](employee-service/src/main/java/com/vvdn/ems/service/DepartmentService.java) caches successful reads in Redis for ten minutes. A cache miss loads the result from PostgreSQL.

| Cache | Lookup | Eviction |
| --- | --- | --- |
| `departments` | Full list | Create, rename or delete |
| `department` | Department ID | Rename or delete that ID |
| `departmentByName` | Exact name | Rename or delete clears all name entries |

The name cache clears on rename so the old name cannot keep resolving to a stale department. Employee lists and salary searches run against PostgreSQL.

## RabbitMQ delivery

1. The employee service saves the employee and raises an application event inside the transaction. The [publisher](employee-service/src/main/java/com/vvdn/ems/event/EmployeeEventPublisher.java) sends JSON to the `employee.events` topic exchange **after commit**, using routing key `employee.created`.
2. The [notification service](notification-service/src/main/java/com/vvdn/notification/config/RabbitConfig.java) binds the durable `notification.employee-created` queue to that key. The [listener](notification-service/src/main/java/com/vvdn/notification/event/EmployeeCreatedListener.java) maps `employeeName` to `name` and skips employees with an existing `WELCOME` record.
3. PostgreSQL enforces [uniqueness on employee ID and type](notification-service/src/main/resources/db/migration/V2__notification_type_unique.sql), including concurrent writes. The service logs the welcome text and recipient.
4. The [listener configuration](notification-service/src/main/resources/application.yaml) allows three retries with a one-second initial delay and a multiplier of two. After retries are exhausted, rejected messages route through `employee.events.dlx` to `notification.employee-created.dlq`.

**Delivery limits.** The employee commit and broker publish are separate operations. A failed publish leaves the employee in PostgreSQL. Consumer retries only cover messages that reach the queue. On a fresh broker, start the notification service before creating employees so its queue and binding exist.

<details>
<summary>Example employee.created event</summary>

```json
{
  "employeeId": 7,
  "employeeName": "Asha Nair",
  "email": "asha.nair@example.com",
  "createdAt": "2026-01-15T10:00:00Z"
}
```

</details>

## Testing and CI

With JDK 25 and Docker running, execute both suites from the repository root. Integration tests use Testcontainers.

```bash
(cd employee-service && ./mvnw clean verify)
(cd notification-service && ./mvnw clean verify)
```

For a faster check without Docker, run `(cd employee-service && ./mvnw test)` for the token and HTTP client unit tests. Use `clean verify` for the full suites, including Maven Failsafe integration tests.

| Suite | What it verifies |
| --- | --- |
| [AccessIT](employee-service/src/test/java/com/vvdn/ems/AccessIT.java) | Login, bearer tokens and role checks |
| [EmployeeWorkflowIT](employee-service/src/test/java/com/vvdn/ems/EmployeeWorkflowIT.java) | Audit fields, stale writes, validation, filters and event publication through a mocked RabbitTemplate |
| [OrganizationIT](employee-service/src/test/java/com/vvdn/ems/OrganizationIT.java) | Department caching, version conflicts, assignments and deletion rules |
| [NotificationHistoryTest](notification-service/src/test/java/com/vvdn/notification/NotificationHistoryTest.java) | PostgreSQL persistence, request validation, ordering and the 50-message limit |
| [EmployeeCreatedListenerIT](notification-service/src/test/java/com/vvdn/notification/EmployeeCreatedListenerIT.java) | RabbitMQ delivery, duplicate events and dead-letter routing |

Testcontainers provisions PostgreSQL for both services, Redis for employee tests and RabbitMQ for notification tests. The employee JaCoCo report is at `employee-service/target/site/jacoco/index.html`. Each module writes test results under `target/surefire-reports` and `target/failsafe-reports`.

The [GitHub Actions workflow](.github/workflows/ci.yml) runs on pull requests and pushes to `main`. A Java 25 matrix verifies each service and builds its Docker image from the verified JAR. CI uploads coverage and retains test reports on failure. Both builds must pass. The workflow ends at image verification and has no deployment step.

## Troubleshooting and shutdown

- **Missing welcome message** — Check `docker compose logs employee-service notification-service`. In the [RabbitMQ console](http://localhost:15672), use your broker credentials to inspect the consumer queue and `notification.employee-created.dlq` for messages that exhausted retries.
- **Database login fails after editing `.env`** — PostgreSQL uses the initial credentials stored in the volume. Restore those settings or update the database role.
- **Port already in use** — The stack publishes HTTP on 8080 and 8082, PostgreSQL on 5433, Redis on 6379 and RabbitMQ on 5672 and 15672.

Run `docker compose down` to remove the containers and retain PostgreSQL data. RabbitMQ has no named volume in this setup. Process pending messages before removing the broker.
