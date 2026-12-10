# Employee Management System

A Spring Boot REST API for managing employees, departments, and projects. Employees can belong to a department and be assigned to projects. The API includes filtering and pagination, request validation, JWT authentication, role-based access control, and OpenAPI documentation.

## Tech stack

- Java 25
- Spring Boot 4.2.0 (Spring MVC, Spring Data JPA, Spring Security)
- PostgreSQL and Flyway
- JWT (JJWT)
- MapStruct
- Maven Wrapper

## Run locally

### Requirements

- JDK 25
- PostgreSQL

The default `dev` profile connects to `localhost:5432/employee_management` as `postgres` with password `vimal`. Create the database first:

```sql
CREATE DATABASE employee_management;
```

Adjust `src/main/resources/application-dev.yml` for your local database, or override the datasource settings with Spring configuration properties. Start the application from the repository root:

```bash
./mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run`. The API listens on `http://localhost:8080`.

Flyway runs the versioned SQL migrations in `src/main/resources/db/migration` at startup. The database must exist first. Hibernate validates the schema and does not create or update tables (`ddl-auto: validate`). Add a new migration when changing the schema; do not edit migrations already applied to a database.

### Production profile

The `prod` profile expects these environment variables:

| Variable | Description |
| --- | --- |
| `PSQL_DB_URL` | JDBC URL, for example `jdbc:postgresql://db-host:5432/employee_management` |
| `PSQL_DB_USERNAME` | Database username |
| `PSQL_DB_PASSWORD` | Database password |

Run with the production profile:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

Or package and launch the application:

```bash
./mvnw clean package
java -jar target/employee-management-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

The default port is `8080`; configure another port with `SERVER_PORT` or `--server.port=...`.

## Authentication and authorization

Register a user, then log in to receive a signed JWT. Registration assigns the `USER` role. In the `dev` profile, the application creates an `ADMIN` account on startup if one does not already exist: username `admin`, password `admin123`. Change or remove this development-only account before using real or shared data.

```bash
curl -i -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"asha","password":"change-me"}'
```

Login returns a JSON object containing `token`, `username`, and `role`. Send the token on protected requests:

```bash
curl http://localhost:8080/api/employees \
  -H 'Authorization: Bearer <token-from-login>'
```

`/api/auth/**`, Swagger/OpenAPI, the root and static assets, and `/actuator/health` are publicly accessible. Other API requests require a valid bearer token. All `DELETE` requests require the `ADMIN` role. A missing or invalid/expired token returns **401 Unauthorized**. A valid token without the required role returns **403 Forbidden** (for example, a `USER` attempting a `DELETE`).

## API documentation

- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

All application endpoints use the `/api` prefix.

## Endpoints

### Authentication

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Register a `USER` account (`201 Created`) |
| `POST` | `/api/auth/login` | Authenticate and return a JWT |

### Employees

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees; supports filters, sorting, and pagination |
| `GET` | `/api/employees/{id}` | Fetch an employee |
| `POST` | `/api/employees` | Create an employee (`201 Created`) |
| `PUT` | `/api/employees/{id}` | Update an employee |
| `DELETE` | `/api/employees/{id}` | Delete an employee (`204 No Content`, admin only) |
| `GET` | `/api/employees/salary?salary={amount}` | Find employees by exact salary |
| `GET` | `/api/employees/salaryMin?minSalary={amount}` | Find employees earning more than the amount |
| `GET` | `/api/employees/salaryMax?maxSalary={amount}` | Find employees earning less than the amount |
| `GET` | `/api/employees/salaryRange?minSalary={amount}&maxSalary={amount}` | Find employees in the inclusive salary range |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign a project to an employee |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove a project assignment (admin only) |

Employee create/update request body:

```json
{
  "name": "Asha Nair",
  "email": "asha.nair@example.com",
  "departmentId": 1,
  "salary": 85000.0
}
```

Name and email are required, email must be valid and unique, and salary and department ID must be nonnegative. A non-null department ID must refer to an existing department. Employee responses include `id`, `name`, `departmentId`, `departmentName`, `email`, `projectNames`, and `salary`.

The employee list accepts `name` (case-insensitive partial match), `departmentId` (exact match), `page` (zero-based), `size`, and `sort` (`property,direction`). Defaults are page `0`, size `10`, and `name,asc`. Example:

```text
GET /api/employees?name=ash&departmentId=1&page=0&size=10&sort=name,asc
```

Paginated results contain `content`, `page`, `size`, `totalElements`, `totalPages`, and `last`.

### Departments

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/departments` | List departments |
| `GET` | `/api/departments/{id}` | Fetch a department |
| `GET` | `/api/departments/name/{name}` | Find a department by exact name |
| `GET` | `/api/departments/{id}/employees` | List a department's employees |
| `POST` | `/api/departments` | Create a department (`201 Created`) |
| `PUT` | `/api/departments/{id}` | Rename a department |
| `DELETE` | `/api/departments/{id}` | Delete a department (`204 No Content`, admin only) |

Create/update body: `{"name":"Engineering"}`. Names must not be blank and must be unique. A department cannot be deleted while employees are assigned to it.

### Projects

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/projects` | List projects |
| `GET` | `/api/projects/{id}` | Fetch a project |
| `POST` | `/api/projects` | Create a project (`201 Created`) |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project (`204 No Content`, admin only) |

Create/update body: `{"name":"Payroll Modernization"}`. Names must not be blank. A project cannot be deleted while employees are assigned to it. Assignment endpoints return the updated employee response.

## Errors

Application error responses use JSON fields `timeStamp`, `status`, `error`, `message`, `path`, and optional `fieldErrors` (a map of invalid field names to messages).

| Status | Meaning |
| --- | --- |
| `400 Bad Request` | Request validation failed or an operation is not allowed, such as deleting an in-use department or project |
| `401 Unauthorized` | A protected request has no valid authentication, or login credentials are invalid |
| `403 Forbidden` | The authenticated user lacks permission, such as a `USER` making a `DELETE` request |
| `404 Not Found` | A requested resource does not exist, or a salary search has no matches |
| `409 Conflict` | Duplicate username, employee email, or department name |
| `500 Internal Server Error` | Unexpected server error |

List endpoints return an empty collection when there are no records. Salary searches return `404` when no employees match.

## CORS

Browser requests to `/api/**` are allowed from `http://localhost:5500`, `http://127.0.0.1:5500`, and `http://localhost:5173`. Allowed methods are `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS`; all request headers are allowed.

## Configuration and logs

`application.yml` sets the application name, port, and schema validation, and activates `dev` by default. The development profile enables SQL output and debug logging for `com.vvdn.ems`, writing to `logs/ems-dev.log`. The production profile uses INFO root logging and writes to `logs/ems-prod.log`. The `logs/` directory is ignored by Git.

The JWT signing key and token lifetime are configured with `app.jwt-secret` and `app.jwt-expiration-ms`. Supply a strong, private Base64 signing key through secure deployment configuration; do not reuse the development value in production.

## Build and tests

```bash
./mvnw clean package
./mvnw test
```

Tests are under `src/test/java`. JaCoCo writes its report to `target/site/jacoco/index.html` during the Maven test phase.

## Project layout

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
src/test/java/  Unit, MVC, security, and application context tests
```
