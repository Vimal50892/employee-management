# Employee Management System

[![CI](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml)

Manage employees, departments and project assignments through a web interface or REST API. Creating an employee also triggers a welcome message. The notification service stores the message in PostgreSQL and logs it locally. It does not deliver email.

| Service | Local address | Storage |
| --- | --- | --- |
| [Employee service](employee-service/) | [Web login](http://localhost:8080/login.html) · [Swagger UI](http://localhost:8080/swagger-ui/index.html) | PostgreSQL `employee_management` and a 10-minute Redis cache for department lookups |
| [Notification service](notification-service/) | [Notification history](http://localhost:8082/api/notifications) | PostgreSQL `notifications` |

The employee service calls the notification service over HTTP. If the call fails with a REST client error, the employee service logs a warning and continues. There is no automatic retry.

[Docker Compose](#docker-compose) · [Local development](#local-development) · [Notification API](#notification-api) · [Employee API reference](#api-reference) · [Build and tests](#build-and-tests)

## Docker Compose

Start both Spring Boot services, PostgreSQL 18 and Redis 7 with [Docker Compose](docker-compose.yaml). You need a running Docker engine with Compose v2. The application images build with Java 25 and Maven inside Docker. Run the commands below from the repository root.

### 1. Configure the shared environment

If you already have a root `.env`, keep it and compare it with [.env.example](.env.example). Otherwise, copy the template. Generate a signing key with OpenSSL.

```bash
cp -n .env.example .env
openssl rand -base64 32
```

Replace all angle-bracket placeholders in `.env`. Paste the generated key into `JWT_SECRET` and keep the file out of Git.

| Root variable | Value for Compose | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Reads the employee database settings and JWT key from the environment. The default `dev` profile uses localhost and its own credentials. |
| `JWT_SECRET` | Base64 output from OpenSSL | Signs employee service tokens |
| `DB_USERNAME` | Choose a username, e.g. `employee_app` | PostgreSQL login shared by both services |
| `DB_PASSWORD` | Choose a strong password | Password for that login |
| `ES_DB_URL` | `jdbc:postgresql://db:5432/employee_management` | Employee database |
| `NS_DB_URL` | `jdbc:postgresql://db:5432/notifications` | Notification database |
| `REDIS_HOST` | `redis` | Cache host |
| `NOTIFICATION_URL` | `http://notification-service:8082` | Notification endpoint used by the employee service |

Compose maps these values to each application's environment. Inside the network, PostgreSQL listens at `db:5432`. From the host, connect to PostgreSQL at `localhost:5433` and Redis at `localhost:6379`.

### 2. Build and start the stack

```bash
docker compose config --quiet
docker compose up --build -d
docker compose ps -a
```

On a fresh volume, PostgreSQL creates `employee_management` and runs [init.sql](docker/postgres/init.sql) to create `notifications`. Each service runs Flyway migrations against its own database and validates its schema.

### 3. Verify startup and sign in

Allow both Spring applications to finish starting. Check that both endpoints report `UP`.

```bash
curl -fsS http://localhost:8082/actuator/health
curl -fsS http://localhost:8080/actuator/health
```

Open the [login page](http://localhost:8080/login.html) and choose **Create account**. New accounts have the `USER` role. The `prod` profile does not seed an administrator. See [local development](#local-development) for the isolated development account.

### Troubleshooting and shutdown

- If Docker cannot connect to its socket, start Docker Engine or Docker Desktop and check `docker info` in the active context.
- If Compose warns about missing variables, check the eight names in the root `.env`. Run `docker compose up -d` after changing values so Compose can recreate affected containers.
- If a service exits, inspect `docker compose logs --tail 100 db employee-service notification-service`.
- If PostgreSQL reports that `notifications` does not exist, an existing volume may have skipped initialization. Confirm the database is missing before creating it with the commands below.

```bash
docker compose exec db sh -c 'psql -U "$POSTGRES_USER" -d postgres -l'
docker compose exec db sh -c 'createdb -U "$POSTGRES_USER" notifications'
docker compose up -d
```

Use `docker compose down` to stop the stack and keep the database. PostgreSQL 18 stores its data under the `pgdata` mount at `/var/lib/postgresql`. Changing credentials in `.env` does not update an existing database login. **`docker compose down -v` deletes the database volume and both databases.**

## Local development

To run the Java services directly, use JDK 25, PostgreSQL with the `createdb` client, and Redis 7. Each service includes its own Maven Wrapper. Run the commands below from the repository root in Bash. Stop the full Compose stack first to free the application and Redis ports.

### 1. Prepare the databases and cache

Start PostgreSQL on port 5432. Replace `employee_app` with a local PostgreSQL login that can create databases. Skip any database that already exists.

```bash
createdb -h localhost -U employee_app employee_management
createdb -h localhost -U employee_app notifications
```

Each service runs its own Flyway migrations and validates its schema on startup. Keep the databases separate so the migration histories stay independent.

If Redis is already running on `localhost:6379`, skip this command. Otherwise, start a local instance with Docker.

```bash
docker run -d --name ems-redis -p 127.0.0.1:6379:6379 redis:7
```

### 2. Configure both services

Create or update the two files below. Replace the sample login and password with the credentials for the databases you created. Generate a signing key with `openssl rand -base64 32` and paste the output into `JWT_SECRET`. Keep both files out of Git.

When running directly, Spring reads the variables below from each service directory. The root Compose file's variable mappings do not apply.

**`employee-service/.env`**

```dotenv
SPRING_PROFILES_ACTIVE=prod
PSQL_DB_URL=jdbc:postgresql://localhost:5432/employee_management
PSQL_DB_USERNAME=employee_app
PSQL_DB_PASSWORD=<local-password>
JWT_SECRET=<generated-key>
REDIS_HOST=localhost
NOTIFICATION_URL=http://localhost:8082
```

**`notification-service/.env`**

```dotenv
DB_URL=jdbc:postgresql://localhost:5432/notifications
DB_USERNAME=employee_app
DB_PASSWORD=<local-password>
```

The employee service uses the `prod` profile here because it reads the database and signing key settings above. The default `dev` profile has its own database credentials and signing key and seeds a local admin account. Use it only for isolated development. To use the same local database with `dev`, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` to the corresponding values above.

### 3. Start the services

Run each command in a separate terminal. The working directory matters because each application imports `.env` relative to it. In an IDE, set the working directory to the corresponding service folder.

```bash
(cd notification-service && ./mvnw spring-boot:run)
```

```bash
(cd employee-service && ./mvnw spring-boot:run)
```

Check both services before signing in.

```bash
curl -fsS http://localhost:8082/actuator/health
curl -fsS http://localhost:8080/actuator/health
```

Open the [login page](http://localhost:8080/login.html) and choose **Create account**. New accounts have the `USER` role. On a fresh database, use the isolated `dev` profile to sign in as `admin` with `admin123` and create departments and projects. Switching profiles does not remove a previously seeded account.

## Notification API

These endpoints run on port 8082 without employee JWT authentication. Keep them private because responses include recipient addresses.

| Method | Endpoint | Result |
| --- | --- | --- |
| `POST` | `/api/notifications/welcome` | Store a welcome message and return the record with `201 Created` |
| `GET` | `/api/notifications` | Return the 50 most recent records, newest ID first |
| `GET` | `/api/notifications?employeeId=1` | Return all records for employee 1, newest ID first |

To check the integration, create an employee in the web interface and use the returned employee ID in the query below. Calling the welcome endpoint manually creates another record.

```bash
curl 'http://localhost:8082/api/notifications?employeeId=1'
```

The employee service sends a JSON body like this to the welcome endpoint.

```json
{"employeeId":1,"name":"Asha","email":"asha@example.com"}
```

## Authentication and authorization

The following sections cover the employee service on port 8080. JWTs expire after one hour. Registration creates a `USER` account and returns `201 Created` with no response body:

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'
```

Log in to receive a signed JWT:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'
```

The response has this shape:

```json
{
  "token": "<jwt>",
  "username": "asha",
  "role": "USER"
}
```

Pass the token as a bearer token on protected requests:

```bash
curl http://localhost:8080/api/employees \
  -H 'Authorization: Bearer <jwt>'
```

`/api/auth/**`, Swagger/OpenAPI, `/`, root-level HTML files, `/js/**`, `/css/**`, and `/actuator/health` are public. Other API routes require authentication. Signed-in users can assign and unassign projects. Deleting employees and managing department or project records require `ADMIN`. A missing or invalid token on a protected route returns `401 Unauthorized`. A valid token without the required role returns `403 Forbidden`. Invalid bearer tokens are ignored by the JWT filter, so public routes can still be reached with one.

## API documentation

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Health check: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

Employee service business endpoints use the `/api` prefix. Unless noted, endpoints below require a bearer token.

## API reference

### Auditing and optimistic locking

Employee, department, and project responses include a numeric `version`. Omit it on creation. For a `PUT`, send the version you read when you started editing. Use the version in the successful response for your next edit.

For example, if `GET /api/departments/1` returns `{"id":1,"name":"Sales","version":3}`, rename the department with this request.

```http
PUT /api/departments/1
Content-Type: application/json
Authorization: Bearer <token>

{"name":"Regional Sales","version":3}
```

A missing, null, or negative version on PUT returns `400 Bad Request`. A stale version returns `409 Conflict`. Fetch the current record, review the changes, and reapply your edits before retrying. Project assignment and removal still take no request body and return the employee’s current version.

Flyway V3 adds creation and modification timestamps, usernames, and a version to these three tables. Existing rows start at version 0 with the migration time and `SYSTEM` as the recorded actor. Spring Data JPA records the authenticated username for new writes and falls back to `SYSTEM` when no authenticated user is available. These columns retain creation and latest modification details only.

### Authentication

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register a `USER`. Returns `201 Created` |
| `POST` | `/api/auth/login` | Authenticate and return a JWT, username, and role |

Both endpoints accept `{"username":"...","password":"..."}`. Neither field can be blank. Duplicate usernames return `409 Conflict`. Invalid credentials return `401 Unauthorized`.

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
| `GET` | `/api/departments/{id}/employees` | List employees in a department |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign an existing project. Returns the updated employee |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove a project assignment as any signed-in user, returns the updated employee |

Use this JSON for creation. For updates, include the current `version` in the same object. `projectIds` is optional. When omitted or `null`, no projects are assigned on create and existing assignments are preserved on update. Send an empty list to clear all assignments.

```json
{
  "name": "Asha Nair",
  "email": "asha.nair@example.com",
  "departmentId": 1,
  "salary": 85000.0,
  "projectIds": [1, 2]
}
```

Name and email are required. Email must be valid and unique. Department ID and salary are required and must be nonnegative. The department must exist. Each supplied project ID must be positive and refer to an existing project. Employee responses include `createdAt`, `createdBy`, `updatedAt`, and `updatedBy` alongside `id`, `name`, `departmentId`, `departmentName`, `email`, `projectNames`, `projectIds`, `salary`, and `version`.

The employee list accepts these query parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `name` | Case-insensitive partial name match | No filter |
| `departmentId` | Exact department ID | No filter |
| `page` | Zero-based page number | `0` |
| `size` | Page size | `10` |
| `sort` | Property and direction, such as `name,asc` | `name,asc` |

Example:

```text
GET /api/employees?name=ash&departmentId=1&page=0&size=10&sort=name,asc
```

The paginated response contains `content`, `page`, `size`, `totalElements`, `totalPages`, and `last`. Salary search endpoints return a list and use strict `>` and `<` comparisons for minimum and maximum searches. The salary range includes both bounds. All salary search parameters are optional in the current API. Searches with no matches return `200 OK` and `[]`.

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

Create with `{"name":"Engineering"}`. To update a record at version 2, send `{"name":"Engineering","version":2}`. The name is required, cannot be blank, and must be unique. A department cannot be deleted while employees are assigned to it.

### Projects

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/projects` | List projects |
| `GET` | `/api/projects/{id}` | Fetch a project by ID |
| `POST` | `/api/projects` | Create a project. Returns `201 Created` |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project. Admin only, returns `204 No Content` |

Create with `{"name":"Payroll Modernization"}`. To update a record at version 2, send `{"name":"Payroll Modernization","version":2}`. A project name is required and cannot be blank. A project cannot be deleted while employees are assigned to it.

## Validation and errors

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

## CORS

Browser requests to `/api/**` are allowed from `http://localhost:5500`, `http://127.0.0.1:5500`, and `http://localhost:5173`. Allowed methods are `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS`. All request headers are allowed.

## Build and tests

Run the Maven Wrapper from each service directory. Start Docker before running either suite. Testcontainers provides PostgreSQL for both services and Redis for the employee service. The notification tests run Flyway migrations and exercise the welcome and history endpoints without a local database or `.env`.

```bash
(cd employee-service && ./mvnw clean verify)
(cd notification-service && ./mvnw clean verify)
```

Run `./mvnw test` in `employee-service` for the token and notification client tests without Docker. Use `clean verify` for the complete suite, including [authentication and permissions](employee-service/src/test/java/com/vvdn/ems/AccessIT.java), [employee workflows](employee-service/src/test/java/com/vvdn/ems/EmployeeWorkflowIT.java), and [departments, projects and caching](employee-service/src/test/java/com/vvdn/ems/OrganizationIT.java). The employee coverage report is at `employee-service/target/site/jacoco/index.html`.

The [CI workflow](.github/workflows/ci.yml) runs on pull requests and pushes to `main`. Its Java 25 matrix runs Maven verification and builds a Docker image for each service.
