# Teamwork and Collaboration

## Repository workflow

- Work is developed on a dedicated Git branch.
- Database, service, UI, web, documentation, and test changes are kept in focused commits.
- Pull requests or branch merges are used to review completed work before integrating into `main`.
- Existing data migrations, security rules, and role authorization are checked before merging.

## Responsibility areas

| Area | Contribution |
| --- | --- |
| Java project structure | Application entry point, service, models, exceptions, Swing UI |
| Database | SQLite schema, JDBC DAOs, migrations, foreign keys, transactions |
| Web/Servlet implementation | Embedded Jetty, Jakarta Servlets, JSON API, sessions, CSRF, HTTPS |
| Frontend | Responsive HTML/CSS, modular JavaScript, validation and API handling |
| Testing | Service, database, servlet, security, concurrency, and frontend asset tests |
| Documentation | README, setup procedure, database design, architecture and demo procedure |

Before final submission, the team should verify the presentation, public repository access,
database setup, desktop launch, browser launch, shared-record demonstration, and test command.
