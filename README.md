# Employee Management System

A REST API for managing employees and departments, built with Java, Spring Boot, Spring Data JPA, and MapStruct.

## Features

- Create, retrieve, update, and delete employees
- Create, retrieve, update, and delete departments
- Assign employees to departments
- Search employees by name or department and filter by salary
- Return department and project details in employee responses
- Create and update the database schema through Hibernate

## Technology and requirements

- JDK 25
- Spring Boot 4.2.0
- Maven (or the included Maven Wrapper, `./mvnw`)
- H2 for local development by default; PostgreSQL is supported through environment variables

## Run locally

No database setup is required for a local run. If PostgreSQL connection variables are not set, the application uses an in-memory H2 database. Its data is cleared when the application stops.

```bash
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. If Maven is installed, you can use `mvn spring-boot:run` instead.

The API base URL is `http://localhost:8080/api`.

## Use PostgreSQL

Create a database, for example:

```sql
CREATE DATABASE employee_management;
```

Set the connection variables before starting the application:

```bash
export PSQL_DB_URL=jdbc:postgresql://localhost:5432/employee_management
export PSQL_DB_USER=postgres
export PSQL_DB_PASSWORD=your_password
./mvnw spring-boot:run
```

Configure the same variables in your IDE's run configuration when launching from the IDE. Hibernate uses `ddl-auto=update` to create or update the schema at startup.

## API

### Employees

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees, optionally filtered |
| `GET` | `/api/employees/{id}` | Get an employee by ID |
| `POST` | `/api/employees` | Create an employee; returns `201 Created` |
| `PUT` | `/api/employees/{id}` | Update an employee |
| `DELETE` | `/api/employees/{id}` | Delete an employee |

Employee request bodies require `name`, `email`, `departmentId`, and `salary`. The department must already exist.

```json
{
  "name": "Asha Nair",
  "email": "asha.nair@example.com",
  "departmentId": 1,
  "salary": 85000.0
}
```

Employee responses include `id`, `name`, `email`, `departmentId`, `departmentName`, `projectNames`, and `salary`.

`GET /api/employees` supports these optional query parameters:

| Parameter | Behavior |
| --- | --- |
| `name` | Case-insensitive partial match |
| `department` | Case-insensitive partial match on department name |
| `salary` | Exact salary match |
| `minSalary` | Salary greater than the supplied value |
| `maxSalary` | Salary less than the supplied value |
| `minSalary` and `maxSalary` | Salary within the range, inclusive |

If more than one filter is supplied, only the first matching filter is applied, in this order: `name`, `department`, `salary`, then salary bounds.

```bash
curl 'http://localhost:8080/api/employees'
curl 'http://localhost:8080/api/employees?name=asha'
curl 'http://localhost:8080/api/employees?department=engineering'
curl 'http://localhost:8080/api/employees?minSalary=50000&maxSalary=100000'
```

### Departments

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/department/{id}` | Get a department by ID |
| `GET` | `/api/department/name/{name}` | Get a department by name |
| `GET` | `/api/department/{id}/employees` | List employees in a department |
| `POST` | `/api/department` | Create a department; returns `201 Created` |
| `PUT` | `/api/department/{id}` | Rename a department |
| `DELETE` | `/api/department/{id}` | Delete a department if it has no employees |

Department request bodies contain a nonblank `name`:

```json
{"name":"Engineering"}
```

Example employee creation:

```bash
curl -X POST 'http://localhost:8080/api/employees' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Nair","email":"asha.nair@example.com","departmentId":1,"salary":85000.0}'
```

## Build and test

```bash
./mvnw clean package
./mvnw test
```

To run the packaged application:

```bash
java -jar target/employee-management-0.0.1-SNAPSHOT.jar
```

## Project layout

```text
src/main/java/com/vvdn/ems/
├── controller/   # HTTP endpoints
├── dto/           # Request and response types
├── mapper/        # MapStruct entity/DTO mappings
├── model/         # JPA entities
├── repository/    # Spring Data persistence queries
└── service/       # Application operations
src/main/resources/application.properties
```
