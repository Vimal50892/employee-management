# Employee Management System

[![CI](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml)

Manage employees, departments and project assignments through a web interface or REST API. Creating an employee also triggers a welcome message. The notification service stores the message in PostgreSQL and logs it locally. It does not deliver email.

| Service | Local address | Storage |
| --- | --- | --- |
| [Employee service](employee-service/) | [Web login](http://localhost:8080/login.html) · [Swagger UI](http://localhost:8080/swagger-ui/index.html) | PostgreSQL `employee_management` and a 10-minute Redis cache for department lookups |
| [Notification service](notification-service/) | [Notification history](http://localhost:8082/api/notifications) | PostgreSQL `notifications` |

The employee service calls the notification service over HTTP. If the call fails with a REST client error, the employee service logs a warning and continues. There is no automatic retry.

[Local setup](#local-setup) · [Docker Compose](#docker-compose) · [Notification API](#notification-api) · [Employee API reference](#api-reference) · [Build and tests](#build-and-tests)

## Local setup

Use JDK 25, PostgreSQL with the `createdb` client, and Redis 7. Each service includes its own Maven Wrapper. Run the commands below from the repository root in a Bash shell.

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

**`employee-service/.env`** ([example](employee-service/.env.example))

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

## Docker Compose

The [Compose file](docker-compose.yaml) defines both services, PostgreSQL (host port 5433) and Redis (6379). **Full-stack startup needs configuration changes.** Use the local setup above until these are addressed.

- [PostgreSQL initialization](docker/postgres/init.sql) currently contains `CREATE TABLE notifications;`. A fresh instance needs `CREATE DATABASE notifications;` instead. Initialization scripts only run on an empty data directory.
- Pass `DB_USERNAME` and `DB_PASSWORD` to the notification container using the PostgreSQL credentials. Compose currently supplies only `DB_URL` to that service.
- Set `NOTIFICATION_URL=http://notification-service:8082` in the employee container. Its default `localhost` points back to the employee container.
- For Compose, supply `PSQL_DB_URL=jdbc:postgresql://db:5432/employee_management`. The local setup uses the host address instead.

To check variable substitution without starting containers or printing credentials, run the following command. The service-level `.env` file needs an explicit path when running Compose from the repository root.

```bash
docker compose --env-file employee-service/.env config --quiet
```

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

Run the Maven Wrapper from each service directory. Start Docker for the employee integration tests, which use Testcontainers. The notification context test loads the application configuration, so point it at a disposable PostgreSQL database with valid credentials.

```bash
(cd employee-service && ./mvnw clean verify)
(cd notification-service && ./mvnw clean verify)
```

For a faster employee test run, use `./mvnw test` inside `employee-service` to skip the Failsafe integration tests. [EmployeeApiIT](employee-service/src/test/java/com/vvdn/ems/EmployeeApiIT.java) covers authentication, validation, pagination, role checks and conflicting updates. After verification, the employee coverage report is at `employee-service/target/site/jacoco/index.html`.

The [CI workflow](.github/workflows/ci.yml) runs on pull requests and pushes to `main`. Its Java 25 matrix runs Maven verification and builds a Docker image for each service.
