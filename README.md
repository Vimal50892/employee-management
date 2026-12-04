# Employee Management System

A REST API for managing employee records, built with Java, Spring Boot, Spring Data JPA, and PostgreSQL.

## Features

- Create, retrieve, update, and delete employee records
- Search names and departments without case sensitivity
- Filter employees by exact salary or salary range
- Map API requests and responses to DTOs with MapStruct
- Create and update the database schema through Hibernate

## Technology

- Java 25
- Spring Boot 4.2.0 (Spring MVC and Spring Data JPA)
- PostgreSQL
- Maven
- MapStruct 1.6.3

## Requirements

- JDK 25
- PostgreSQL
- Maven, or use the included Maven Wrapper (`./mvnw`)

## Configure the database

Create a PostgreSQL database named `employee_management`. For example, from `psql`:

```sql
CREATE DATABASE employee_management;
```

The application reads its connection URL and credentials from `PSQL_DB_URL`, `PSQL_DB_USER`, and `PSQL_DB_PASSWORD`. Set them in the shell before starting the application:

```bash
export PSQL_DB_URL=jdbc:postgresql://localhost:5432/employee_management
export PSQL_DB_USER=postgres
export PSQL_DB_PASSWORD=your_password
```

Hibernate uses `ddl-auto=update` to create or update the schema at startup. These settings are in `src/main/resources/application.properties`.

## Run the application

```bash
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. With Maven installed, you can use `mvn spring-boot:run` instead.

The API is available at `http://localhost:8080/api`.

To build and run a JAR:

```bash
./mvnw clean package
java -jar target/employee-management-0.0.1-SNAPSHOT.jar
```

## API

All endpoints use the `/api` base path. Employee request bodies contain `name`, `department`, `email`, and `salary`; responses also include the generated `id`.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/api/employees` | List employees, optionally filtered (see below) |
| `GET` | `/api/employees/{id}` | Get one employee by ID |
| `POST` | `/api/employees` | Create an employee; returns `201 Created` |
| `PUT` | `/api/employees/{id}` | Replace an employee's editable fields |
| `DELETE` | `/api/employees/{id}` | Delete an employee |

### List and filter employees

`GET /api/employees` accepts these optional query parameters:

| Parameter | Behavior |
| --- | --- |
| `name` | Case-insensitive partial match |
| `department` | Case-insensitive partial match |
| `salary` | Exact salary match |
| `minSalary` | Salary greater than the supplied value |
| `maxSalary` | Salary less than the supplied value |
| `minSalary` and `maxSalary` | Salary between the supplied values, inclusive |

Examples:

```bash
curl 'http://localhost:8080/api/employees'
curl 'http://localhost:8080/api/employees?name=asha'
curl 'http://localhost:8080/api/employees?department=engineering'
curl 'http://localhost:8080/api/employees?minSalary=50000&maxSalary=100000'
```

When more than one filter is provided, the controller applies the first matching filter in this order: `name`, `department`, `salary`, then salary bounds. If a filter finds no employees, the current implementation returns all employees. With no filter, it also returns all employees.

### Create an employee

```bash
curl -X POST 'http://localhost:8080/api/employees' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Nair","department":"Engineering","email":"asha.nair@example.com","salary":85000.0}'
```

Example response:

```json
{
  "id": 1,
  "name": "Asha Nair",
  "department": "Engineering",
  "email": "asha.nair@example.com",
  "salary": 85000.0
}
```

### Update or delete an employee

```bash
curl -X PUT 'http://localhost:8080/api/employees/1' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Asha Nair","department":"Platform","email":"asha.nair@example.com","salary":95000.0}'

curl -X DELETE 'http://localhost:8080/api/employees/1'
```

## Project layout

```text
src/main/java/com/vvdn/ems/
├── controller/   # HTTP endpoints
├── dto/           # Employee request and response types
├── mapper/        # MapStruct entity/DTO mappings
├── model/         # JPA entity
├── repository/    # Spring Data persistence queries
└── service/       # Application operations
src/main/resources/application.properties
```

## Tests

Run the test suite with:

```bash
./mvnw test
```

The application context test may require PostgreSQL to be available with the database and credentials configured above.

## Startup check

The application was not fully verified in the current development environment. Java 25 is available and Maven reached the Spring Boot run goal, but startup could not proceed because required Maven artifacts were missing from the local cache and the environment could not download them. Run the command above in an environment with Maven Central access and PostgreSQL configured to confirm startup.
