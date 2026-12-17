# Employee Management System

[![CI](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml)

A Spring Boot REST API and web interface for managing employees, departments, and projects. Employees belong to a department and can be assigned to multiple projects. The API provides employee filtering, pagination, salary searches, request validation, JWT authentication, role based authorization, and OpenAPI documentation.

## Contents

- [Requirements](#requirements)
- [Run with Docker Compose](#run-with-docker-compose)
- [Run locally](#run-locally)
- [Web interface](#web-interface)
- [Configuration](#configuration)
- [Authentication and authorization](#authentication-and-authorization)
- [API documentation](#api-documentation)
- [API reference](#api-reference)
- [Validation and errors](#validation-and-errors)
- [CORS](#cors)
- [Build and tests](#build-and-tests)
- [Continuous integration](#continuous-integration)
- [Logs](#logs)
- [Project structure](#project-structure)

## Requirements

- **Docker Compose** runs both the application and PostgreSQL. You only need Docker with the Compose plugin.
- **Local development** requires JDK 25 and PostgreSQL. Use the included Maven Wrapper (`./mvnw`).

## Run with Docker Compose

For a fresh checkout, run `cp .env.example .env` in the repository root. If you already have a `.env`, update it in place. Replace both placeholders before starting the containers. Generate a JWT signing key with `openssl rand -base64 32`.

```dotenv
SPRING_PROFILES_ACTIVE=prod
PSQL_DB_URL=jdbc:postgresql://db:5432/employee_management
PSQL_DB_USERNAME=employee_app
PSQL_DB_PASSWORD=<choose-a-password>
JWT_SECRET=<paste-generated-key>
```

```bash
docker compose up --build
```

Open the [login page](http://localhost:8080/login.html). The `prod` profile skips the development admin account. New accounts have the `USER` role.

The application connects to PostgreSQL at `db:5432` inside Compose. Database clients on the host can use `localhost:5433`. Run `docker compose down` to stop the services and keep the database in the `pgdata` volume.

## Run locally

The default `dev` profile connects to PostgreSQL at `localhost:5432/employee_management` with username `postgres` and password `vimal`. These are local development defaults from `application-dev.yml`; change them for your environment and do not use them for shared or production data.

Create the database, then start the application from the repository root:

```sql
CREATE DATABASE employee_management;
```

```bash
./mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run`. The API listens on `http://localhost:8080`.

Flyway applies the SQL migrations in `src/main/resources/db/migration` at startup. Hibernate validates the database schema (`ddl-auto: validate`); it does not create or update tables. Add a new Flyway migration for schema changes instead of editing migrations that have already been applied.

The `dev` profile creates an `admin` account on startup if one does not already exist:

- Username: `admin`
- Password: `admin123`
- Role: `ADMIN`

This account is for local development. Set a new password or remove the account before using non-development data. New registrations receive the `USER` role.

## Web interface

Open [the login page](http://localhost:8080/login.html) and choose **Create account** to register as a `USER`. After login, admins can open **Departments** or **Projects** from the Employees navigation to list, create, rename and delete records.

## Configuration

`application.yml` sets the application name, default active profile (`dev`), port (`8080`), Hibernate validation, and Actuator exposure. Override settings with the corresponding Spring environment variables or command line properties.

The `prod` profile requires:

| Environment variable | Purpose | Example |
| --- | --- | --- |
| `PSQL_DB_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://db-host:5432/employee_management` |
| `PSQL_DB_USERNAME` | Database username | `employee_app` |
| `PSQL_DB_PASSWORD` | Database password | Set securely in the deployment environment |
| `JWT_SECRET` | Base64 encoded JWT signing key | Generate and store a strong secret securely |

Run using the production profile:

```bash
PSQL_DB_URL='jdbc:postgresql://localhost:5432/employee_management' \
PSQL_DB_USERNAME='employee_app' \
PSQL_DB_PASSWORD='change-this' \
JWT_SECRET='base64-encoded-secret' \
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

Or package and launch the application:

```bash
./mvnw clean package
java -jar target/employee-management-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

Set `SERVER_PORT` or `--server.port` to use a port other than `8080`. JWT expiration is configured by `app.jwt-expiration-ms` and is currently one hour (`3600000` milliseconds). Keep the signing key private and use a different key outside local development.

## Authentication and authorization

Register with a username and password. Registration creates a `USER` account and returns `201 Created` with no response body:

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

`/api/auth/**`, Swagger/OpenAPI, `/`, root-level HTML files, `/js/**`, `/css/**`, and `/actuator/health` are public. Other API routes require authentication. Signed-in users can assign and unassign projects. Deleting employees and managing department or project records require `ADMIN`. A missing or invalid token on a protected route returns `401 Unauthorized`; a valid token without the required role returns `403 Forbidden`. Invalid bearer tokens are ignored by the JWT filter, so public routes can still be reached with one.

## API documentation

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)
- Health check: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

All application endpoints use the `/api` prefix. Unless noted, endpoints below require a bearer token.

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
| `POST` | `/api/auth/register` | Register a `USER`; returns `201 Created` |
| `POST` | `/api/auth/login` | Authenticate and return a JWT, username, and role |

Both endpoints accept `{"username":"...","password":"..."}`. Neither field can be blank. Duplicate usernames return `409 Conflict`; invalid credentials return `401 Unauthorized`.

### Employees

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees, with optional filters and pagination |
| `GET` | `/api/employees/{id}` | Fetch one employee |
| `POST` | `/api/employees` | Create an employee; returns `201 Created` |
| `PUT` | `/api/employees/{id}` | Replace employee details |
| `DELETE` | `/api/employees/{id}` | Delete an employee; admin only, returns `204 No Content` |
| `GET` | `/api/employees/salary?salary={amount}` | Find employees with exactly the given salary |
| `GET` | `/api/employees/salaryMin?minSalary={amount}` | Find employees earning more than the given amount |
| `GET` | `/api/employees/salaryMax?maxSalary={amount}` | Find employees earning less than the given amount |
| `GET` | `/api/employees/salaryRange?minSalary={amount}&maxSalary={amount}` | Find employees in the inclusive salary range |
| `GET` | `/api/departments/{id}/employees` | List employees in a department |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign an existing project; returns the updated employee |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove a project assignment as any signed-in user, returns the updated employee |

Use this JSON for creation. For updates, include the current `version` in the same object. `projectIds` is optional; when omitted or `null`, no projects are assigned on create and existing assignments are preserved on update. Send an empty list to clear all assignments.

```json
{
  "name": "Asha Nair",
  "email": "asha.nair@example.com",
  "departmentId": 1,
  "salary": 85000.0,
  "projectIds": [1, 2]
}
```

Name and email are required; email must be valid and unique. Department ID and salary are required and must be nonnegative. The department must exist. Each supplied project ID must be positive and refer to an existing project. Employee responses include `createdAt`, `createdBy`, `updatedAt`, and `updatedBy` alongside `id`, `name`, `departmentId`, `departmentName`, `email`, `projectNames`, `projectIds`, `salary`, and `version`.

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

The paginated response contains `content`, `page`, `size`, `totalElements`, `totalPages`, and `last`. Salary search endpoints return a list and use strict `>` and `<` comparisons for minimum and maximum searches; the range endpoints include both endpoints. All salary search parameters are optional in the current API. Searches with no matches return `200 OK` and `[]`.

### Departments

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/departments` | List departments |
| `GET` | `/api/departments/{id}` | Fetch a department by ID |
| `GET` | `/api/departments/name/{name}` | Fetch a department by exact name |
| `GET` | `/api/departments/{id}/employees` | List employees assigned to a department |
| `POST` | `/api/departments` | Create a department; returns `201 Created` |
| `PUT` | `/api/departments/{id}` | Rename a department |
| `DELETE` | `/api/departments/{id}` | Delete a department; admin only, returns `204 No Content` |

Create with `{"name":"Engineering"}`. To update a record at version 2, send `{"name":"Engineering","version":2}`. The name is required, cannot be blank, and must be unique. A department cannot be deleted while employees are assigned to it.

### Projects

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/projects` | List projects |
| `GET` | `/api/projects/{id}` | Fetch a project by ID |
| `POST` | `/api/projects` | Create a project; returns `201 Created` |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project; admin only, returns `204 No Content` |

Create with `{"name":"Payroll Modernization"}`. To update a record at version 2, send `{"name":"Payroll Modernization","version":2}`. A project name is required and cannot be blank. A project cannot be deleted while employees are assigned to it.

## Validation and errors

| Status | Meaning |
| --- | --- |
| `200 OK` | Successful read, update, assignment, or removal; empty list results are `[]` |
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

Browser requests to `/api/**` are allowed from `http://localhost:5500`, `http://127.0.0.1:5500`, and `http://localhost:5173`. Allowed methods are `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS`; all request headers are allowed.

## Build and tests

| Command | What it runs |
| --- | --- |
| `./mvnw test` | Runs the standard test suite, excluding `*IT` integration tests. |
| `./mvnw clean package` | Cleans the build, runs the standard tests, and packages the application. |
| `./mvnw clean verify` | Packages the application and runs both the standard and integration tests. |
| `./mvnw -Dtest=EmployeeApiIT test` | Runs only the employee API integration tests. |

Start Docker before running integration tests. Testcontainers starts a temporary PostgreSQL database for `EmployeeApiIT` and `EmployeeRepositoryIT`. The first run may need to download the `postgres:18.6` image.

[EmployeeApiIT](src/test/java/com/vvdn/ems/EmployeeApiIT.java) uses MockMvc to check employee creation and retrieval, input validation, missing records, and unauthenticated requests. It also verifies these scenarios.

| Scenario | Expected result |
| --- | --- |
| Update an employee, then fetch it by ID | GET returns the updated name, email, and salary. |
| Submit an outdated employee version after another user edits the record | PUT returns `409 Conflict`. The saved edit and its audit details remain unchanged. |
| Delete an employee as `ADMIN`, then fetch it by ID | DELETE returns `204` and GET returns `404`. |
| Create a second employee with the same email | POST returns `409 Conflict`. |
| List 15 employees with `size=10` | Both pages report `totalElements=15`. Page 0 contains 10 employees and page 1 contains 5. |
| Attempt deletion as `USER` | DELETE returns `403 Forbidden` and the employee remains accessible. |

After `./mvnw clean verify`, open `target/site/jacoco/index.html` to review code coverage.

## Continuous integration

The [CI workflow](.github/workflows/ci.yml) runs on pull requests and pushes to `main`. It runs `./mvnw -B verify` with Java 25, then builds the Docker image as `ems:ci`.

Download `coverage-reports` from the workflow run when JaCoCo output is available. On failure, the workflow also uploads available Surefire and Failsafe reports as `test-reports`.

## Logs

The development profile enables SQL output and debug logging for `com.vvdn.ems`, writing to `logs/ems-dev.log`. The production profile uses INFO root logging and writes to `logs/ems-prod.log`. The `logs/` directory is ignored by Git.

## Project structure

```text
src/main/java/com/vvdn/ems/
  config/       Application properties, CORS, security, and OpenAPI configuration
  controller/   REST endpoints
  dto/          Request and response records
  exception/    API exceptions and global error handling
  mapper/       MapStruct mappings
  model/        JPA entities
  repository/   Spring Data repositories
  security/     JWT authentication and user details
  service/      Business logic
src/main/resources/
  application*.yml
  db/migration/ Flyway SQL migrations
  static/       Static UI assets
src/test/java/  Unit, MVC, security, application context, and integration tests
```
