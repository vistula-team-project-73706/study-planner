# Diagrams

## Architecture

The example shows how a request goes through the application.
Every feature (`task`, `course`, `dashboard`) uses the same layers.

```mermaid
flowchart TD
    browser["Browser<br/>index.html, style.css, app.js"]
    subgraph app["Spring Boot application"]
        security["Spring Security<br/>checks the login and the CSRF token"]
        controller["Controller (REST API)<br/>receives the request and validates the data"]
        service["Service<br/>application logic, checks the owner"]
        repository["Repository<br/>Spring Data JPA"]
        flyway["Flyway<br/>creates the tables at startup"]
    end
    database[("PostgreSQL")]

    browser -->|"HTTP request, JSON"| security
    security --> controller
    controller --> service
    service --> repository
    repository -->|"SQL"| database
    flyway -->|"V1, V2, V3"| database
```

The response goes back the same way, and `app.js` shows the data on the page.

## Database

```mermaid
erDiagram
    app_users ||--o{ courses : "has"
    app_users ||--o{ tasks : "has"
    courses |o--o{ tasks : "groups"

    app_users {
        bigint id PK
        varchar(30) username UK "required"
        varchar(100) password_hash "required, BCrypt"
    }
    courses {
        bigint id PK
        bigint user_id FK "required"
        varchar(100) name "required"
    }
    tasks {
        bigint id PK
        bigint user_id FK "required"
        bigint course_id FK "optional"
        varchar(100) title "required"
        varchar(1000) description "optional"
        date due_date "optional"
        varchar(10) priority "LOW, MEDIUM, HIGH"
        varchar(15) status "TODO, IN_PROGRESS, DONE"
        integer estimated_hours "optional, 1-100"
    }
```

- One user has many courses and many tasks. Deleting a user also deletes them (`ON DELETE CASCADE`).
- A task can belong to one course or to no course. Deleting a course keeps its tasks (`ON DELETE SET NULL`).
- Flyway also creates its own table, `flyway_schema_history`, to remember which migrations have run.
