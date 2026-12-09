# Employee Management System

A Spring Boot REST API for managing employees, departments, and projects. Employees belong to a department and can be assigned to multiple projects. The API provides CRUD operations, employee filters and salary searches, request validation, structured error responses, and OpenAPI documentation.

## Technology

- Java 25
- Spring Boot 4.2.0, Spring MVC, Spring Data JPA, and Jakarta Bean Validation
- PostgreSQL with Flyway schema migrations
- MapStruct for DTO/entity mapping
- springdoc OpenAPI / Swagger UI
- Maven (Maven Wrapper included)

## Getting started

### Prerequisites

- JDK 25 (ensure `java -version` reports Java 25)
- PostgreSQL

The default `dev` profile connects to `localhost:5432` and expects a database named `employee_management`. Create the database before starting the service, for example:

```sql
CREATE DATABASE employee_management;
```

The checked-in development profile uses the PostgreSQL username `postgres` and password `vimal`. Change `src/main/resources/application-dev.yml` to match your local PostgreSQL credentials, or supply Spring datasource properties as command-line/environment overrides.

Run the application from the project root:

```bash
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. The API listens on `http://localhost:8080`; its resource base path is `/api`.

### Production profile

The `prod` profile reads the PostgreSQL connection settings from these environment variables:

| Variable | Value |
| --- | --- |
| `PSQL_DB_URL` | JDBC URL, for example `jdbc:postgresql://db-host:5432/employee_management` |
| `PSQL_DB_USERNAME` | Database username |
| `PSQL_DB_PASSWORD` | Database password |

Set the variables in your shell or deployment environment, then run:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

For a packaged application, build and launch it with:

```bash
./mvnw clean package
java -jar target/employee-management-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

The app uses port `8080` by default. Override it with `--server.port=...` or `SERVER_PORT`.

## Database and migrations

Flyway applies SQL migrations from `src/main/resources/db/migration` when the application starts. `V1__create_employee_schema.sql` creates:

- `departments`, with a unique, required department name
- `employee`, with employee details and a nullable department foreign key
- `projects`, with required project names
- `employee_projects`, a join table for employee/project assignments

The database itself must already exist. On first startup, Flyway creates the application tables and records the migration in `flyway_schema_history`. Hibernate uses `ddl-auto: validate`, so it validates the migrated schema and does not create or alter tables. Add a new versioned migration for schema changes; do not modify a migration already applied to a database. If adopting a database that already contains these tables, reconcile or baseline it with Flyway before starting the app.

## API reference

All endpoints are under `/api`. Interactive API documentation is available at:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### Employees

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees; optional name/department filters, sorting, and pagination |
| `GET` | `/api/employees/{id}` | Fetch one employee |
| `POST` | `/api/employees` | Create an employee (`201 Created`) |
| `PUT` | `/api/employees/{id}` | Replace an employee's submitted details |
| `DELETE` | `/api/employees/{id}` | Delete an employee (`204 No Content`) |
| `GET` | `/api/employees/salary?salary={amount}` | Find employees with exactly the given salary |
| `GET` | `/api/employees/salaryMin?minSalary={amount}` | Find employees with salary strictly greater than the amount |
| `GET` | `/api/employees/salaryMax?maxSalary={amount}` | Find employees with salary strictly less than the amount |
| `GET` | `/api/employees/salaryRange?minSalary={amount}&maxSalary={amount}` | Find employees within the inclusive salary range |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign an employee to a project |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove an employee from a project |

The employee request body requires a nonblank name, valid email address, nonnegative department ID, and nonnegative salary. The department must exist, and email addresses must be unique:

```json
{
  "name": "Asha Nair",
  "email": "asha.nair@example.com",
  "departmentId": 1,
  "salary": 85000.0
}
```

Employee responses contain `id`, `name`, `departmentId`, `departmentName`, `email`, `projectNames`, and `salary`.

#### Employee filters and pagination

`GET /api/employees` accepts:

- `name`: case-insensitive partial name match
- `departmentId`: exact department ID match
- `page`: zero-based page number
- `size`: page size
- `sort`: Spring Data sort expression (`property,direction`)

When omitted, page is `0`, size is `10`, and results are sorted by `name` ascending. For example:

```text
GET /api/employees?name=ash&departmentId=1&page=0&size=10&sort=name,asc
```

The response contains `content`, `page`, `size`, `totalElements`, `totalPages`, and `last`:

```json
{
  "content": [
    {
      "id": 1,
      "name": "Asha Nair",
      "departmentId": 1,
      "departmentName": "Engineering",
      "email": "asha.nair@example.com",
      "projectNames": [],
      "salary": 85000.0
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "last": true
}
```

### Departments

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/departments` | List departments |
| `GET` | `/api/departments/{id}` | Fetch a department |
| `GET` | `/api/departments/name/{name}` | Find a department by exact name |
| `GET` | `/api/departments/{id}/employees` | List employees assigned to a department |
| `POST` | `/api/departments` | Create a department (`201 Created`) |
| `PUT` | `/api/departments/{id}` | Rename a department |
| `DELETE` | `/api/departments/{id}` | Delete a department (`204 No Content`) |

Create/update body:

```json
{"name":"Engineering"}
```

Department names must not be blank and must be unique. A department cannot be deleted while employees are assigned to it.

### Projects

| Method | Endpoint | Behavior |
| --- | --- | --- |
| `GET` | `/api/projects` | List projects |
| `GET` | `/api/projects/{id}` | Fetch a project |
| `POST` | `/api/projects` | Create a project (`201 Created`) |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project (`204 No Content`) |

Create/update body:

```json
{"name":"Payroll Modernization"}
```

Project names must not be blank. A project cannot be deleted while employees are assigned to it. Assignment endpoints return the updated employee response.

### Errors and status codes

Errors use a JSON object with `timeStamp`, `status`, `error`, `message`, `path`, and optional `fieldErrors` (a map of invalid field names to messages).

| Status | Meaning |
| --- | --- |
| `400 Bad Request` | Request validation failed or an operation is not allowed (such as deleting an in-use department/project) |
| `404 Not Found` | Requested resource does not exist; salary searches also return 404 when no employees match |
| `409 Conflict` | Duplicate employee email or department name |
| `500 Internal Server Error` | Unexpected server error |

List endpoints return an empty array when no records exist. Salary search endpoints return 404 when there are no matches.

## CORS

The API permits browser requests from `http://localhost:5500`, `http://127.0.0.1:5500`, and `http://localhost:5173` for `/api/**`. Allowed methods are `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS`; all request headers are allowed.

## Configuration and logs

`application.yml` sets the application name, port, and `ddl-auto: validate`, and activates the `dev` profile by default. The development profile enables SQL logging and debug logs for `com.vvdn.ems`, writing to `logs/ems-dev.log`. The production profile uses INFO root logging and writes to `logs/ems-prod.log`. The `logs/` directory is ignored by Git.

## Build and tests

```bash
./mvnw clean package
./mvnw test
```

Tests are under `src/test/java`. JaCoCo is configured to generate a coverage report during the Maven test phase at `target/site/jacoco/index.html`.

## Project layout

```text
src/main/java/com/vvdn/ems/
  config/       Application properties, CORS, and OpenAPI configuration
  controller/   REST endpoints
  dto/          Request and response records
  exception/    API exceptions and global error handling
  mapper/       MapStruct mappings
  model/        JPA entities
  repository/   Spring Data repositories
  service/      Business logic
src/main/resources/
  application*.yml
  db/migration/ Flyway SQL migrations
src/test/java/  Unit, MVC, and application context tests
```
