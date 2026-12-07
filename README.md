# ApexInsight

ApexInsight is a complete employee performance and development app with **two interfaces backed by the same Java service and SQLite database**:

- A role-based Java Swing desktop application.
- A responsive browser portal served locally by Java Servlets.

Managers can manage employee accounts, write and edit dated performance reviews, set measurable goals, track progress, and export reports. Employees can read their own feedback history, update their goal progress, review upcoming deadlines, export personal reports, and securely change their password.

## Start the application

Install a **JDK 17 or newer** and open a terminal in the project folder. On Windows, run:

```powershell
.\run-apexinsight.cmd
```

The launcher uses the included Maven Wrapper, so a separate Maven installation is not necessary. On first use, Maven downloads the configured Maven version and project dependencies. The desktop app opens; its sign-in screen includes **Open the web portal**. The browser portal is at <http://127.0.0.1:8085/>.

You can also start the app directly from PowerShell:

```powershell
.\mvnw.cmd exec:java
```

Build and test the project without opening the GUI:

```powershell
.\mvnw.cmd clean verify
```

### Demo sign-ins (development only)

| Account | Username | Password | Job title |
| --- | --- | --- | --- |
| Manager | `manager` | `manager123` | Manager |
| Aryan | `aryan` | `aryan123` | Product Manager |
| Shikha | `shikha` | `shikha123` | Software Engineer |
| Tanvi | `tanvi` | `tanvi123` | UX Designer |

Employees have distinct **job titles and departments**; their access role is Employee. Click an account in the browser sign-in panel to fill in its demo credentials. The manager can add, edit, and remove employees and reset employee passwords from **Team accounts**.

Demo accounts are disabled when `APEXINSIGHT_ENVIRONMENT=production` or
`-Dapexinsight.environment=production`. In production, provide a secure initial manager through
environment variables or JVM properties; no known credentials are created:

```powershell
$env:APEXINSIGHT_ENVIRONMENT="production"
$env:APEXINSIGHT_BOOTSTRAP_USERNAME="admin"
$env:APEXINSIGHT_BOOTSTRAP_FULL_NAME="Site Administrator"
$env:APEXINSIGHT_BOOTSTRAP_PASSWORD="<a-long-random-password>"
.\mvnw.cmd exec:java
```

The bootstrap password should be injected by a secrets manager and changed after first sign-in.

On first start, ApexInsight creates demo accounts with salted PBKDF2 password hashes. If you already have the earlier ApexInsight database, the startup migration preserves reviews and goals while mapping the original Alex, Sam, and Taylor demo accounts to Aryan, Shikha, and Tanvi. Their demo sign-ins then use the passwords listed above. Keep a backup of the database before using any migration with important data.

## Desktop application features

**Manager:** performance overview with recent-versus-prior 30-day review ratings and at-risk or overdue goal counts; search and filter review history; create, edit, and delete dated reviews; assign, search, edit, and delete goals; track a due date, status, and 0–100% progress; create and update employee profiles; reset employee passwords; and export visible report tables to CSV.

**Employee:** a private dashboard; a searchable, read-only feedback history; personal review and goal CSV exports; goal progress updates (completion automatically sets the goal to Completed); and a password-change screen that verifies the current password.

Sign-in, password hashing, database reads/writes, and file exports run in background workers so the Swing event thread remains responsive. Actions show progress and clear validation or error messages. Destructive actions require confirmation.

## Browser portal and Servlets

The embedded Jetty server uses Jakarta Servlet 5.0 APIs. It serves a responsive, accessible HTML/CSS/JavaScript interface and a JSON servlet API for sign-in, employees, reviews, goals, manager-only review and goal insights, progress updates, password changes, and sign-out. The desktop and browser interfaces use the same validated service, role checks, DAO classes, and SQLite records.

The server deliberately **binds only to `127.0.0.1`**, not the public network. Its port defaults to `8085`; change it when starting with:

```powershell
.\mvnw.cmd "-Dapexinsight.web.port=8090" exec:java
```

Then open <http://127.0.0.1:8090/>. Sign-in creates a time-limited server-side HTTP session. The JSON API requires its application request header, rejects oversized and malformed request bodies, returns explicit authorization/validation errors, and sends no-store, content-security, and content-type headers. Do not expose this demo's HTTP server to a network or use its sample passwords for production.

## Data storage and database connectivity

The application creates `data/apexinsight.db` in the project folder. The SQLite JDBC connection enables foreign keys, WAL journaling, and a five-second busy timeout. To use a different file, set the JVM property when starting:

```powershell
.\mvnw.cmd "-Dapexinsight.db=C:\data\apexinsight.db" exec:java
```

The schema is initialized and migrated at application start:

- `users` stores a unique login, display name, `MANAGER`/`EMPLOYEE` access role, department, job title, random password salt, and PBKDF2 password hash.
- `evaluations` stores the employee and reviewer references, a rating constrained to 1–5, detailed feedback, and its creation time.
- `goals` stores an employee, description, due date, validated status, and progress constrained to 0–100.

Employee records own their reviews and goals; deleting an employee cascades to those records after a confirmation. Deleting a review or goal does not affect any other employee's records. Indexed foreign-key references, parameterized SQL statements, and database transactions keep writes consistent.

### Schema migrations

Versioned migrations are stored in `src/main/resources/db/migrations/` and applied once through the
`schema_migrations` table:

- `V1__initial_schema.sql` creates users, evaluations, goals, and indexes.
- `V2__add_user_job_title.sql` adds employee job titles to existing databases.

Never commit `data/*.db`, database WAL/SHM files, or database backups. The repository `.gitignore`
also excludes `*.bak` files under `data/`.

## Production HTTPS and CSRF

The local server is HTTP only when no TLS properties are configured. To serve HTTPS locally or on a
trusted private host, configure a PKCS12/JKS keystore:

```powershell
.\mvnw.cmd "-Dapexinsight.tls.keyStore=C:\secrets\apexinsight.p12" `
  "-Dapexinsight.tls.keyStorePassword=<keystore-password>" exec:java
```

The equivalent environment variables are `APEXINSIGHT_TLS_KEYSTORE`,
`APEXINSIGHT_TLS_KEYSTORE_PASSWORD`, and `APEXINSIGHT_TLS_KEY_MANAGER_PASSWORD`.
When HTTPS is active, Jetty marks session cookies `Secure`, `HttpOnly`, and `SameSite=Strict`.
State-changing API requests require the `X-ApexInsight-Request` and session-bound
`X-ApexInsight-CSRF` headers and reject mismatched browser origins.

## Reproducible desktop and web demonstration

1. Start once with `.\run-apexinsight.cmd` or `.\mvnw.cmd exec:java`.
2. In the browser, open <http://127.0.0.1:8085/>.
3. Sign in as the same manager account in either the Swing application or browser portal.
4. Add or update an employee, review, or goal in one interface.
5. Refresh or open the record in the other interface; both interfaces read the same
   `data/apexinsight.db` through `ApexInsightService` and the JDBC DAOs.

## Project design and Java concepts

### Architecture

```mermaid
flowchart LR
    Desktop[Java Swing desktop] --> Service[ApexInsightService]
    Browser[Responsive web portal] --> Servlets[Jakarta Servlets]
    Servlets --> Service
    Service --> DAOs[User, Evaluation and Goal DAOs]
    DAOs --> SQLite[(SQLite database)]
```

### Database design

```mermaid
erDiagram
    USERS ||--o{ EVALUATIONS : employee
    USERS ||--o{ EVALUATIONS : reviewer
    USERS ||--o{ GOALS : owns
    USERS {
        integer id PK
        text username UK
        text full_name
        text role
        text department
        text job_title
        text password_salt
        text password_hash
    }
    EVALUATIONS {
        integer id PK
        integer employee_id FK
        integer manager_id FK
        integer rating
        text feedback
        text created_at
    }
    GOALS {
        integer id PK
        integer employee_id FK
        text title
        text description
        text due_date
        text status
        integer progress
    }
```

| Area | Implementation |
| --- | --- |
| **OOP, inheritance, and polymorphism** | Abstract `User`, specialized `Manager` and `Employee` classes, and role-specific Swing views and authorization. |
| **Interfaces** | `Searchable` shares safe generic search across employee, review, and goal records; `ProgressTrackable` supports reusable progress summaries; `Database.WriteOperation<T>` defines transactional writes. |
| **Collections and generics** | Typed lists for employees, reviews, and goals; generic filters, DAO APIs, tables, and background tasks. |
| **Exception handling** | `AppException` with `ValidationException` and `AuthorizationException`; visible failures instead of success-shaped fallbacks. |
| **Multithreading and synchronization** | SwingWorkers and Jetty worker threads keep I/O off the GUI thread. A fair `ReentrantLock` serializes in-process SQLite writes; SQLite transactions, WAL mode, and a busy timeout support concurrent reads safely. |
| **Database operation classes** | `UserDao`, `EvaluationDao`, and `GoalDao` own prepared JDBC reads and transactional create/update/delete operations; `Database` manages connections, schema, and migration. |
| **JDBC connectivity** | Xerial SQLite JDBC is used for the local persistent database. |
| **Servlet/web integration** | Embedded Jetty Jakarta Servlets serve the browser UI and authenticated JSON API without a separate application server. |

### Source layout

```text
src/main/java/com/apexinsight/
  Main.java                    application startup
  data/                        SQLite connection management and JDBC DAOs
  model/                       users, roles, reviews, goals, shared interfaces
  service/                     validation, authorization, application workflows
  ui/                          Swing sign-in and manager/employee dashboards
  web/                         embedded Jetty servlet server and JSON API
src/main/resources/web/        browser portal, stylesheet, and client application
src/test/java/com/apexinsight/ service, database migration, concurrency, and web tests
```

## Tests

```powershell
.\mvnw.cmd test
```

JUnit 5 and a temporary SQLite file test both role sign-ins, employee privacy, manager authorization, review create/edit/delete, goal creation/editing/progress, manager insight date windows and overdue counts, empty-period behavior, account and password management, invalid input, sample-account migration without lost review history, concurrent database writes, servlet login and sessions, request protection, and the employee/manager JSON API.

Team responsibilities and the repository collaboration process are documented in
[TEAMWORK.md](TEAMWORK.md).
