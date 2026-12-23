# Employee Management System

[![CI](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Vimal50892/employee-management/actions/workflows/ci.yml)

Manage employees, departments, salaries and project assignments through a browser or REST API. Creating an employee also queues a welcome email. You can check delivery history and replay failed notifications after fixing the cause.

[Quick start](#quick-start) · [Architecture](#architecture) · [API guide](#api-guide) · [Email delivery and recovery](#email-delivery-and-recovery) · [Local development](#local-development) · [Testing](#testing) · [Troubleshooting](#troubleshooting)

## Quick start

Use Docker Compose, Bash and OpenSSL. Run commands from the repository root. The Dockerfiles build both Spring Boot services with Java 25.

> **Upgrading an existing stack?** Read [Preserve broker data](#preserve-broker-data) before running Compose. Recreating an older RabbitMQ container can leave its messages behind.

### 1. Configure the stack

Copy the templates without overwriting existing settings. The last command generates a signing key.

```bash
cp -n .env.example .env
cp -n employee-service/.env.example employee-service/.env
cp -n notification-service/.env.example notification-service/.env
openssl rand -base64 32
```

| File | What to set |
| --- | --- |
| [`.env`](.env.example) | Choose `DB_PASSWORD` and `RABBITMQ_PASSWORD`. The default usernames are both `ems`. |
| [`employee-service/.env`](employee-service/.env.example) | Paste the generated key into `JWT_SECRET`. Keep `SPRING_PROFILES_ACTIVE=dev` for this walkthrough. |
| [`notification-service/.env`](notification-service/.env.example) | Enter the sending Gmail address in `SMTP_USERNAME` and its app password in `SMTP_PASSWORD`. Copy the **same** `JWT_SECRET` here to enable administrator replay. |

Keep the database URLs and Redis hostname from the templates when using Compose. Keep secrets out of version control.

### 2. Start both services

```bash
docker compose config --quiet
docker compose up -d --build
docker compose ps -a
```

Wait for both health endpoints to report `UP`. On a fresh broker, the notification service needs time to declare its queue and binding before the first employee is created.

```bash
curl -fsS http://localhost:8082/actuator/health
curl -fsS http://localhost:8080/actuator/health
```

### 3. Create an employee and check delivery

1. Open the [login page](http://localhost:8080/login.html). On a fresh development database, sign in with `admin` and `admin123`.
2. Create a department such as Engineering. Create a project if you want to assign it immediately.
3. Add an employee with a salary, the department and a unique email address **you control**. This sends real email.
4. Open [notification history](http://localhost:8082/api/notifications). Find the employee ID and refresh until the status changes. `SENT` means the SMTP server accepted the email. For `FAILED`, see [Email delivery and recovery](#email-delivery-and-recovery).

**Keep this stack on a private development machine.** Compose publishes database, cache and broker ports. Notification history exposes recipient addresses without authentication. The `dev` profile creates the default administrator if the username is available. Switching to `prod` leaves existing accounts in the database.

## Architecture

```mermaid
flowchart LR
    Client[Browser or API client] --> E[Employee service]
    E --> DB[(employee_management)]
    E --> R[(Redis)]
    E -->|employee.created| Q[RabbitMQ]
    Q --> N[Notification service]
    N --> H[(notifications)]
    N --> M[Gmail SMTP]
    Client -->|History or admin replay| N
    Q -->|Rejected delivery| D[Dead-letter queue]
    D -->|Manual replay| N
    N -->|Republish| Q
```

| Component | Local address | Responsibility |
| --- | --- | --- |
| [Employee service](employee-service/) | [localhost:8080](http://localhost:8080/login.html) | Serves the UI, authenticates users, manages records and publishes employee creation events |
| [Notification service](notification-service/) | [localhost:8082](http://localhost:8082/api/notifications) | Consumes events, sends welcome emails, records outcomes and handles replay |
| PostgreSQL 18.6 | `localhost:5433` | Hosts separate employee and notification databases |
| Redis 7 | `localhost:6379` | Caches department lookups for ten minutes |
| RabbitMQ 4 | `localhost:5672` · [Management console](http://localhost:15672) | Routes employee events and retains rejected messages |

On first initialization, PostgreSQL creates `employee_management` and runs [init.sql](docker/postgres/init.sql) to create `notifications`. Each service applies its own Flyway migrations and validates its schema at startup.

The [department service](employee-service/src/main/java/com/vvdn/ems/service/DepartmentService.java) caches the department list, individual IDs and exact names. Creating a department invalidates the list. Renaming or deleting one also evicts its ID and clears name lookups. Employee and salary searches query PostgreSQL directly.

## API guide

Explore the employee endpoints in [Swagger UI](http://localhost:8080/swagger-ui/index.html) or download the [OpenAPI specification](http://localhost:8080/v3/api-docs). All paths in this section use port `8080` unless marked otherwise.

### Authentication and roles

`POST /api/auth/register` creates a regular `USER`. `POST /api/auth/login` returns `token`, `username` and `role`. Both accept a JSON object with nonblank `username` and `password`. Send the token as `Authorization: Bearer <token>`. It expires after one hour.

| Access | Operations |
| --- | --- |
| Public | Register, sign in, open the UI or API docs, check health, read notification history on port 8082 |
| USER and ADMIN | Read employees, departments and projects, create or edit employees, assign and remove projects |
| ADMIN only | Delete employees, manage departments and projects, replay dead letters on port 8082 |

### Create an employee from the terminal

This example uses `curl` and `jq` on a fresh development stack. It creates a department and uses the returned ID. If Engineering already exists, fetch it with `GET /api/departments/name/Engineering` instead of creating it again.

```bash
API=http://localhost:8080/api
TOKEN=$(curl -fsS "$API/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | jq -er '.token')
AUTH="Authorization: Bearer $TOKEN"

DEPT_ID=$(curl -fsS "$API/departments" -H "$AUTH" \
  -H 'Content-Type: application/json' -d '{"name":"Engineering"}' | jq -er '.id')

read -rp 'Recipient email address: ' EMAIL
EMPLOYEE=$(jq -n --arg email "$EMAIL" --argjson dept "$DEPT_ID" \
  '{name:"Asha Rao", email:$email, departmentId:$dept, salary:75000}' |
  curl -fsS "$API/employees" -H "$AUTH" -H 'Content-Type: application/json' -d @-)
echo "$EMPLOYEE" | jq
EMPLOYEE_ID=$(echo "$EMPLOYEE" | jq -er '.id')
curl -fsS "http://localhost:8082/api/notifications?employeeId=$EMPLOYEE_ID" | jq
```

The final request can return `[]` while the consumer is still processing the event. Repeat that request to check progress.

### Employees

| Method | Path | Result |
| --- | --- | --- |
| GET | `/api/employees` | Filtered page of employees |
| POST | `/api/employees` | New employee and HTTP 201 |
| GET, PUT, DELETE | `/api/employees/{id}` | Read, replace or delete one employee |
| POST, DELETE | `/api/employees/{id}/projects/{projectId}` | Assign or remove a project and return the updated employee |
| GET | `/api/employees/salary?salary=75000` | Exact salary |
| GET | `/api/employees/salaryMin?minSalary=50000` | Salary strictly above the minimum |
| GET | `/api/employees/salaryMax?maxSalary=90000` | Salary strictly below the maximum |
| GET | `/api/employees/salaryRange?minSalary=50000&maxSalary=90000` | Salary within both bounds, inclusive |

Filter by a case-insensitive partial `name` or an exact `departmentId`. Pagination defaults to `page=0`, `size=10` and `sort=name,asc`.

```bash
curl -fsS -H "$AUTH" \
  "$API/employees?name=asha&departmentId=$DEPT_ID&page=0&size=10&sort=salary,desc"
```

The page contains `content`, `page`, `size`, `totalElements`, `totalPages` and `last`. Salary queries return lists.

Employee writes require a nonblank name, a unique valid email, an existing department ID and a nonnegative salary. Each project ID must be positive and refer to an existing project.

| `projectIds` value | On creation | On update |
| --- | --- | --- |
| Omitted or `null` | No assignments | Keep current assignments |
| `[]` | No assignments | Clear all assignments |
| List of IDs | Assign listed projects | Replace all assignments with the list |

### Departments and projects

| Method | Path | Action |
| --- | --- | --- |
| GET, POST | `/api/departments` | List or create departments |
| GET, PUT, DELETE | `/api/departments/{id}` | Read, rename or delete a department |
| GET | `/api/departments/name/{name}` | Look up an exact department name |
| GET | `/api/departments/{id}/employees` | List employees in a department |
| GET, POST | `/api/projects` | List or create projects |
| GET, PUT, DELETE | `/api/projects/{id}` | Read, rename or delete a project |

Create either resource with a nonblank name such as `{"name":"Migration"}`. Move employees out of a department or remove project assignments before deleting the resource.

### Updates and conflicts

Employee, department and project responses include a `version`. Omit it on creation. For a `PUT`, read the latest record and send its version with the edited fields. For example, to rename a department currently at version 3, send `{"name":"Platform","version":3}`.

If another writer saved changes first, fetch the current record, review the differences and reapply your edit. Project assignment and removal use the IDs in the URL and need no body. Audit fields include `createdAt`, `createdBy`, `updatedAt` and `updatedBy`.

| HTTP status | What to check |
| --- | --- |
| 400 | Invalid input, missing or negative update version, or a resource still in use |
| 401 | Incorrect login, missing bearer token or expired credentials |
| 403 | The account lacks the required role |
| 404 | The requested record or route does not exist |
| 409 | Stale version, duplicate username, employee email or department name |

## Email delivery and recovery

The [publisher](employee-service/src/main/java/com/vvdn/ems/event/EmployeeEventPublisher.java) sends a JSON event after the employee transaction commits. The [listener](notification-service/src/main/java/com/vvdn/notification/event/EmployeeCreatedListener.java) accepts both `name` and the older `employeeName` field.

```json
{
  "employeeId": 42,
  "name": "Asha Rao",
  "email": "asha@example.com",
  "createdAt": "2026-01-15T10:00:00Z"
}
```

| RabbitMQ resource | Name |
| --- | --- |
| Topic exchange | `employee.events` |
| Routing key | `employee.created` |
| Processing queue | `notification.employee-created` |
| Dead-letter exchange | `employee.events.dlx` |
| Dead-letter queue (DLQ) and routing key | `notification.employee-created.dlq` |

### Check notification history

Use `GET /api/notifications` on **port 8082** for the latest 50 records, newest first. Add `?employeeId=42` for one employee's history. Each record contains `id`, `employeeId`, `recipient`, `status` and `createdAt`.

| Status | Meaning |
| --- | --- |
| `PENDING` | A notification record exists and delivery has yet to finish. |
| `SENT` | SMTP accepted the message. Inbox delivery can still fail. |
| `FAILED` | A mail attempt failed. More attempts may follow. |
| `RECORDED` | A historical record exists from before delivery tracking. Replay skips it. |

The [notification service](notification-service/src/main/java/com/vvdn/notification/service/NotificationService.java) locks a single row per employee and notification type. Retries use the stored recipient. Repeated events skip `SENT` and `RECORDED` rows.

### What gets retried

[Listener settings](notification-service/src/main/resources/application.yaml) allow one initial attempt and three retries, with delays of 1, 2 and 4 seconds. SMTP timeouts and temporary database connectivity failures can use all four attempts. [Retry exclusions](notification-service/src/main/java/com/vvdn/notification/config/RabbitConfig.java) send validation, message conversion, SMTP authentication and mail parsing failures straight to recovery.

RabbitMQ routes rejected messages to the DLQ when retries are exhausted or excluded. A malformed event can reach the DLQ before a history row exists. The DLQ has no automatic replay schedule.

### Replay failed messages

1. Inspect the [RabbitMQ console](http://localhost:15672) and notification logs. Fix the underlying problem first. Replaying an invalid payload leaves its contents unchanged.
2. Confirm that both services use the same `JWT_SECRET`. A blank notification secret disables replay. Sign in as an administrator using the [terminal example](#create-an-employee-from-the-terminal).
3. Start with one message. Check history and queue counts before increasing the batch size.

```bash
curl -fsS -X POST -H "$AUTH" \
  'http://localhost:8082/api/notifications/dlq/replay?limit=1'
```

The limit defaults to 10 and accepts 1–100. A response of `{"replayed":1}` means RabbitMQ confirmed and routed one publication. Check history separately for the email outcome.

The [replay service](notification-service/src/main/java/com/vvdn/notification/service/DeadLetterService.java) reads without acknowledging, republishes to `employee.events` with `employee.created`, then waits up to five seconds for confirmation and checks for a mandatory return. It acknowledges the original only after success. A rejected, unroutable or unconfirmed publication stops the batch and requeues the original. Earlier acknowledgements stand.

**Delivery limits.** The employee commit and initial publication are separate operations. A failed initial publish can leave an employee without a queued event. An uncertain replay confirmation can cause duplicate delivery. A crash between SMTP acceptance and the database commit can also cause a second email.

### Preserve broker data

[Compose](docker-compose.yaml) mounts `rabbitmq-data` at `/var/lib/rabbitmq` and sets a stable hostname of `rabbitmq`. PostgreSQL uses `pgdata`.

Before replacing a broker that used an older hostname or volume, pause publishers and drain the processing queue. Check both ready and unacknowledged counts across all queues, including the DLQ. Resolve and replay failures or transfer remaining messages to another durable broker and verify them before removing the original container. A new volume does not import old messages automatically.

## Local development

To run the applications directly, install JDK 25 and complete the [environment setup](#1-configure-the-stack). Start only the dependencies in Docker.

```bash
docker compose stop employee-service notification-service
docker compose up -d db redis rabbitmq
```

Compose reads shared credentials from the root `.env` and loads application settings from each service's `.env`. When running on the host, each application reads only the file in its working directory. In **both terminals**, export the four shared values from the root file and override container addresses.

```bash
export DB_USERNAME='ems' DB_PASSWORD='replace-with-your-database-password'
export RABBITMQ_USERNAME='ems' RABBITMQ_PASSWORD='replace-with-your-broker-password'
export PSQL_DB_USERNAME="$DB_USERNAME" PSQL_DB_PASSWORD="$DB_PASSWORD"
export PSQL_DB_URL=jdbc:postgresql://localhost:5433/employee_management
export DB_URL=jdbc:postgresql://localhost:5433/notifications
export REDIS_HOST=localhost RABBITMQ_HOST=localhost
```

Start the notification service in the first terminal and the employee service in the second.

```bash
(cd notification-service && ./mvnw spring-boot:run)
```

```bash
(cd employee-service && ./mvnw spring-boot:run)
```

For a separate frontend, the [employee CORS configuration](employee-service/src/main/java/com/vvdn/ems/config/CorsConfig.java) allows `http://localhost:5500`, `http://127.0.0.1:5500` and `http://localhost:5173` on `/api/**`. It accepts GET, POST, PUT, DELETE and OPTIONS with any request headers.

**Upgrading from one environment file** — Move `ES_DB_URL` to the employee file as `PSQL_DB_URL` and `NS_DB_URL` to the notification file as `DB_URL`. Move SMTP settings into the notification file. Keep shared database and broker credentials at the root. Retire any old `compose.local.yaml` override and unset `COMPOSE_FILE`.

## Testing

Run the full suites with JDK 25 and a container runtime accessible to Testcontainers. The tests provision isolated dependencies and mock SMTP, so no live Gmail account is needed.

```bash
(cd employee-service && ./mvnw clean verify)
(cd notification-service && ./mvnw clean verify)
```

- [Employee tests](employee-service/src/test/java/com/vvdn/ems/) cover authentication, permissions, validation, auditing, concurrent edits, caching, project assignments and event publication.
- [Notification tests](notification-service/src/test/java/com/vvdn/notification/) cover retry classification, delivery history, duplicate suppression, dead-letter routing, administrator access, successful replay and preservation of unroutable messages.

For a quick check without containers, run the employee unit tests and the notification retry policy test.

```bash
(cd employee-service && ./mvnw test)
(cd notification-service && ./mvnw -Dtest=RabbitConfigTest test)
```

Each module writes reports to `target/surefire-reports` and `target/failsafe-reports`. Open `employee-service/target/site/jacoco/index.html` for employee coverage.

[GitHub Actions](.github/workflows/ci.yml) verifies both modules on pull requests and pushes to `main`, then builds each Docker image from its verified JAR. The workflow uploads employee coverage and retains test reports on failure.

## Troubleshooting

| Symptom | First checks |
| --- | --- |
| An application exits at startup | Run `docker compose ps -a` and inspect the service logs. Check the three environment files and published ports. |
| PostgreSQL rejects credentials | A retained volume keeps the original database roles. Restore matching credentials or update the database role. |
| The notifications database is missing | The initialization script runs only on a fresh database volume. Check that `notifications` exists on the current PostgreSQL instance. |
| An employee exists but history is empty | Check the publisher logs, processing queue binding and DLQ. Confirm the listener was running when the event was published. |
| Mail repeatedly fails | Check Gmail credentials, SMTP connectivity on port 587 and the recipient address. Inspect the DLQ before replaying. |
| Replay returns 503 | Check for a blank notification signing secret, unavailable broker, missing binding or confirmation timeout. Inspect queue counts before repeating the request. |

```bash
docker compose logs --tail=100 employee-service notification-service
docker compose logs --tail=100 db redis rabbitmq
```

Use `docker compose stop` to pause the stack. After [broker migration](#preserve-broker-data), `docker compose down` removes containers while retaining named volumes. Adding `-v` deletes the stored database and broker data.
