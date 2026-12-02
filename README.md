# EMPLOYEE MANAGEMENT SYSTEM

An Employee Management System built using Java and Spring Boot, designed to simplify employee information management through a RESTful API.

The application uses Spring Data JPA for database operations and PostgreSQL for persistent data storage. It follows a modular, layered architecture that promotes separation of concerns, making the application easier to maintain, extend, and scale.

This project serves as a practical exploration of backend development concepts, including REST API development, database integration, object-relational mapping (ORM), and exception handling.

## Tech Stack

- Language: Java
- Framework: Spring Boot
- Database: PostgreSQL
- ORM: Spring Data JPA / Hibernate
- Build Tool: Maven
- Version Control: Git & GitHub

## Project Goals

- Develop RESTful APIs for employee management.
- Implement database integration using Spring Data JPA.
- Understand and apply layered backend architecture.
- Implement proper validation and exception handling.
- Build a maintainable and extensible backend application.

## Database

PostgreSQL is used as the database management system (DBMS). The application connects to a database named `employee_management`, configured through the JDBC URL in the `application.properties` file.

Currently, the application uses a single `Employee` entity to manage employee records.

As the application evolves, additional entities and tables will be introduced, with appropriate relationships and database normalization.

## How to run

1. Clone the repository:

   ```bash
   git clone https://github.com/Vimal50892/employee-management.git
   ```

2. Navigate to the project directory:

   ```bash
   cd employee-management
   ```

3. Ensure PostgreSQL is running and the database is configured correctly in `application.properties`.

4. Start the application using Maven:

   ```bash
   mvn spring-boot:run
   ```

5. The application should now be running. You can interact with it through the REST API.

## List of endpoints

| Method | Path | Action |
|---|---|---|
| GET | `/ems` | Retrieve all employees |
| GET | `/ems/searchId/{id}` | Retrieve an employee by ID |
| GET | `/ems/searchName/{name}` | Search employees by name |
| GET | `/ems/searchDept/{dept}` | Retrieve employees by department |
| GET | `/ems/searchSalary/{salary}` | Find employees with an exact salary |
| POST | `/ems/create` | Create a new employee |
| PUT | `/ems/update/{id}` | Update an existing employee |
| DELETE | `/ems/delete/{id}` | Delete an employee by ID |
