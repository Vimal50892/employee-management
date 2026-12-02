# Employee Management System (EMS)

An Employee Management System built using Java and Spring Boot, designed to simplify employee information management through a RESTful API.

The application uses Spring Data JPA for database operations and PostgreSQL for persistent data storage. It follows a modular, layered architecture (Controller → Service → Repository) that promotes separation of concerns, making the application easier to maintain, extend, and scale.

This project serves as a practical exploration of backend development concepts, including REST API development, database integration, object-relational mapping (ORM), and exception handling.

## Features

- Create, read, update, and delete (CRUD) employee records
- Search employees by ID, name, department, or salary
- Automatic schema management via Hibernate (`ddl-auto=update`), so no manual table creation is needed
- Layered architecture with constructor-based dependency injection

## Tech Stack

| Category        | Technology                          |
|-----------------|-------------------------------------|
| Language        | Java 25                             |
| Framework       | Spring Boot 4.2 (Spring Web MVC)    |
| ORM             | Spring Data JPA / Hibernate 7       |
| Database        | PostgreSQL                          |
| Connection Pool | HikariCP                            |
| Build Tool      | Maven (Maven Wrapper included)      |
| Version Control | Git & GitHub                        |

## Project Goals

- Develop RESTful APIs for employee management.
- Implement database integration using Spring Data JPA.
- Understand and apply layered backend architecture.
- Implement proper validation and exception handling.
- Build a maintainable and extensible backend application.

## Project Structure

```
src/main/java/com/vvdn/ems
├── EmployeeManagementApplication.java   # Application entry point
├── controller/
│   └── EmployeeController.java          # REST endpoints
├── service/
│   └── EmployeeService.java             # Business logic
├── repository/
│   └── EmployeeRepository.java          # Data access (Spring Data JPA)
└── model/
    └── Employee.java                    # JPA entity
src/main/resources
└── application.properties               # Datasource & JPA configuration
```

## Data Model

Currently, the application uses a single `Employee` entity, mapped to the `employee` table:

| Field        | Type     | Notes                         |
|--------------|----------|-------------------------------|
| `id`         | `Long`   | Primary key, auto-generated   |
| `name`       | `String` |                               |
| `department` | `String` |                               |
| `email`      | `String` |                               |
| `salary`     | `Double` |                               |

As the application evolves, additional entities and tables will be introduced, with appropriate relationships and database normalization.

## Prerequisites

- **JDK 25**
- **PostgreSQL** (running locally on port `5432`)
- **Maven** (optional; the bundled `./mvnw` wrapper can be used instead)

## Database Setup

The application connects to a PostgreSQL database named `employee_management`. Hibernate creates and updates the `employee` table automatically on startup, so you only need to create the database itself.

1. Make sure PostgreSQL is running:

   ```bash
   sudo systemctl start postgresql
   ```

2. Open the PostgreSQL shell as the `postgres` user:

   ```bash
   sudo -u postgres psql
   ```

3. Create the database and set a password for the user the application will connect as:

   ```sql
   CREATE DATABASE employee_management;
   ALTER USER postgres PASSWORD 'your_password';
   \q
   ```

   > **Tip:** For anything beyond local development, create a dedicated user instead of using the `postgres` superuser:
   >
   > ```sql
   > CREATE USER ems_user WITH PASSWORD 'your_password';
   > CREATE DATABASE employee_management OWNER ems_user;
   > ```

4. **Enable password authentication (Fedora / RHEL / CentOS).** On these distributions PostgreSQL uses `ident` authentication for local TCP connections by default, which causes this startup error:

   ```
   FATAL: Ident authentication failed for user "postgres"
   ```

   To fix it, edit `/var/lib/pgsql/data/pg_hba.conf` and change `ident` to `scram-sha-256` for the localhost entries:

   ```
   host    all    all    127.0.0.1/32    scram-sha-256
   host    all    all    ::1/128         scram-sha-256
   ```

   Then reload PostgreSQL:

   ```bash
   sudo systemctl reload postgresql
   ```

## Configuration

Database connection settings live in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/employee_management
spring.datasource.username=postgres
spring.datasource.password=your_password

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

Update the username and password to match your PostgreSQL setup. You can also override them at runtime with environment variables, so credentials stay out of source control:

```bash
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_password
```

## How to Run

1. Clone the repository:

   ```bash
   git clone https://github.com/Vimal50892/employee-management.git
   ```

2. Navigate to the project directory:

   ```bash
   cd employee-management
   ```

3. Complete the [Database Setup](#database-setup) and [Configuration](#configuration) steps above.

4. Start the application:

   ```bash
   mvn spring-boot:run
   ```

   Or, without a local Maven installation:

   ```bash
   ./mvnw spring-boot:run        # Linux / macOS
   mvnw.cmd spring-boot:run      # Windows
   ```

5. The API is now available at **http://localhost:8080/ems**.

### Building a JAR

```bash
mvn clean package
java -jar target/employee-management-0.0.1-SNAPSHOT.jar
```

## API Endpoints

Base URL: `http://localhost:8080/ems`

| Method | Path                         | Action                              | Success Response |
|--------|------------------------------|-------------------------------------|------------------|
| GET    | `/ems`                       | Retrieve all employees              | `200 OK`         |
| GET    | `/ems/searchId/{id}`         | Retrieve an employee by ID          | `200 OK`         |
| GET    | `/ems/searchName/{name}`     | Search employees by name            | `200 OK`         |
| GET    | `/ems/searchDept/{dept}`     | Retrieve employees by department    | `200 OK`         |
| GET    | `/ems/searchSalary/{salary}` | Find employees with an exact salary | `200 OK`         |
| POST   | `/ems/create`                | Create a new employee               | `201 Created`    |
| PUT    | `/ems/update/{id}`           | Update an existing employee         | `200 OK`         |
| DELETE | `/ems/delete/{id}`           | Delete an employee by ID            | `200 OK`         |

### Request Body (Create / Update)

```json
{
  "name": "Asha Nair",
  "department": "Engineering",
  "email": "asha.nair@example.com",
  "salary": 85000.0
}
```

### Example Requests

**Create an employee**

```bash
curl -X POST http://localhost:8080/ems/create \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha Nair","department":"Engineering","email":"asha.nair@example.com","salary":85000.0}'
```

Response (`201 Created`):

```json
{
  "id": 1,
  "name": "Asha Nair",
  "department": "Engineering",
  "email": "asha.nair@example.com",
  "salary": 85000.0
}
```

**Get all employees**

```bash
curl http://localhost:8080/ems
```

**Search by department**

```bash
curl http://localhost:8080/ems/searchDept/Engineering
```

**Update an employee**

```bash
curl -X PUT http://localhost:8080/ems/update/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha Nair","department":"Platform","email":"asha.nair@example.com","salary":95000.0}'
```

**Delete an employee**

```bash
curl -X DELETE http://localhost:8080/ems/delete/1
```

Response: `Employee removed successfully`

## Running Tests

```bash
mvn test
```

> Note: The default context test starts the full application, so PostgreSQL must be running and reachable.

## Known Limitations

- Requesting a non-existent ID on update or delete returns `500 Internal Server Error` instead of `404 Not Found`.
- Name, department, and salary searches use exact matches only.
- Request bodies are not validated yet (for example, there are no email format or required-field checks).

