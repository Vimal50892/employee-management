# Employee Management System

A REST API for managing employees, departments, and projects, built with Java, Spring Boot, Spring Data JPA, and MapStruct.

## Requirements and run

- JDK 25
- Spring Boot 4.2.0
- Maven, or the included Maven Wrapper (`./mvnw`)
- H2 by default; PostgreSQL is supported through environment variables

Start locally with the in-memory H2 database:

```bash
./mvnw spring-boot:run
```

The API base URL is `http://localhost:8080/api`. H2 data is cleared when the application stops. To use PostgreSQL, create a database and set `PSQL_DB_URL`, `PSQL_DB_USER`, and `PSQL_DB_PASSWORD` before startup. Hibernate uses `ddl-auto=update`.

## API

All entity collections use plural resource names: `/employees`, `/departments`, and `/projects`. Collection `GET` endpoints return an empty JSON array when there are no matching entities.

### Employees

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/employees` | List all employees or filter by query parameters |
| `GET` | `/api/employees/{id}` | Get one employee |
| `POST` | `/api/employees` | Create an employee (`201 Created`) |
| `PUT` | `/api/employees/{id}` | Update an employee |
| `DELETE` | `/api/employees/{id}` | Delete an employee (`204 No Content`) |
| `POST` | `/api/employees/{id}/projects/{projectId}` | Assign an employee to a project |
| `DELETE` | `/api/employees/{id}/projects/{projectId}` | Remove an employee from a project |

Employee request body:

```json
{"name":"Asha Nair","email":"asha.nair@example.com","departmentId":1,"salary":85000.0}
```

The referenced department must exist and email addresses must be unique. Employee responses include department identifiers and name, project names, and salary.

`GET /api/employees` accepts optional filters. Name and department are case-insensitive partial matches; salary is exact; `minSalary` and `maxSalary` select salary boundaries (both together are inclusive). If multiple filters are provided, the first matching filter is used in this order: name, department, salary, salary bounds.

### Departments

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/departments` | List all departments |
| `GET` | `/api/departments/{id}` | Get one department |
| `GET` | `/api/departments/name/{name}` | Find a department by exact name |
| `GET` | `/api/departments/{id}/employees` | List employees in a department |
| `POST` | `/api/departments` | Create a department (`201 Created`) |
| `PUT` | `/api/departments/{id}` | Rename a department |
| `DELETE` | `/api/departments/{id}` | Delete a department with no employees (`204 No Content`) |

Department request body: `{"name":"Engineering"}`. Names must be nonblank and unique.

### Projects

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/projects` | List all projects |
| `GET` | `/api/projects/{id}` | Get one project |
| `POST` | `/api/projects` | Create a project (`201 Created`) |
| `PUT` | `/api/projects/{id}` | Rename a project |
| `DELETE` | `/api/projects/{id}` | Delete a project with no assigned employees (`204 No Content`) |

Project request body: `{"name":"Payroll Modernization"}`.

## Errors

Errors use a JSON response containing a timestamp, HTTP status, message, request path, and optional field validation details. Missing resources return `404`, duplicate resources return `409`, invalid operations return `400`, and invalid request fields return `400`.

## Build and test

```bash
./mvnw clean package
./mvnw test
```
