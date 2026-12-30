# Study Planner

A web application that helps students keep track of their study tasks and deadlines.

- **Application:** runs locally, see [Run locally](#run-locally)
- **Repository:** <https://github.com/vistula-team-project-73706/study-planner>

## Features

- Create an account, log in and log out
- Add, edit, finish and delete tasks
- Set a deadline, priority and status
- Add, rename and delete courses, and choose a course for a task
- Search tasks and filter them by status and course
- Estimate the study time of a task and see the total time left
- See the nearest deadlines first, with overdue tasks marked
- See the number of all, finished and overdue tasks, a progress bar and the tasks in each course
- Each user can access only their own tasks

## Technologies

Java 21, Spring Boot (Web MVC, Security, Data JPA, Validation), PostgreSQL, Flyway,
HTML, CSS, JavaScript, JUnit, MockMvc and Docker.

## Architecture

The browser calls the REST API with `fetch`. The backend has three layers:

1. **Controller** receives the HTTP request and validates the data.
2. **Service** contains the application logic and checks who owns the data.
3. **Repository** reads and writes data in PostgreSQL.

| Package | Purpose |
|---|---|
| `user` | Accounts and registration |
| `task` | Tasks |
| `course` | Courses |
| `dashboard` | Task numbers for the dashboard |
| `config` | Security and health check |
| `error` | JSON error responses |

See [docs/DIAGRAMS.md](docs/DIAGRAMS.md) for the architecture and database diagrams.

Decisions:

- Login uses a server session with an HttpOnly cookie. Changing requests also need a CSRF token.
- Passwords are stored as BCrypt hashes.
- Opening another user's task returns 404, so the API does not reveal that it exists.
- Flyway creates the tables from the SQL files in `src/main/resources/db/migration`.

## Run locally

You need Java 21 or newer and PostgreSQL. Maven is included.

```bash
createdb study_planner
```

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>. On Windows use `mvnw.cmd` instead of `./mvnw`.

By default the application connects as your system user without a password.
To change this, set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

## Tests

```bash
./mvnw test
```

The tests use an in-memory H2 database, so PostgreSQL is not needed.

## REST API

| Method | Path | Description | Success |
|---|---|---|---|
| POST | `/api/auth/register` | Create an account | 201 |
| POST | `/api/auth/login` | Log in (form data) | 204 |
| POST | `/api/auth/logout` | Log out | 204 |
| GET | `/api/auth/me` | Current user | 200 |
| GET | `/api/tasks` | List own tasks | 200 |
| GET | `/api/tasks/{id}` | Get one task | 200 |
| POST | `/api/tasks` | Create a task | 201 |
| PUT | `/api/tasks/{id}` | Update a task | 200 |
| DELETE | `/api/tasks/{id}` | Delete a task | 204 |
| GET | `/api/courses` | List own courses | 200 |
| POST | `/api/courses` | Create a course | 201 |
| PUT | `/api/courses/{id}` | Rename a course | 200 |
| DELETE | `/api/courses/{id}` | Delete a course, its tasks are kept | 204 |
| GET | `/api/dashboard` | Numbers of own tasks | 200 |
| GET | `/api/health` | Health check | 200 |

Example body for creating or updating a task:

```json
{
  "title": "Finish lab report",
  "description": "Add the test results",
  "dueDate": "2027-01-15",
  "priority": "HIGH",
  "status": "TODO",
  "estimatedHours": 3,
  "courseId": 1
}
```

`description`, `dueDate`, `estimatedHours` (1-100) and `courseId` are optional.
Priority: `LOW`, `MEDIUM`, `HIGH`. Status: `TODO`, `IN_PROGRESS`, `DONE`.

Task responses also contain `courseId` and `courseName`.

`GET /api/tasks` accepts optional filters, which can be used alone or together:

| Parameter | Description |
|---|---|
| `search` | Text in the title or description, upper and lower case are treated the same |
| `status` | `TODO`, `IN_PROGRESS` or `DONE` |
| `courseId` | Tasks of one course |

Example: `/api/tasks?search=report&status=TODO&courseId=1`

Example body for creating or renaming a course:

```json
{ "name": "Databases" }
```

Example response of `/api/dashboard`:

```json
{
  "allTasks": 3,
  "finishedTasks": 1,
  "overdueTasks": 1,
  "courses": [
    { "courseId": 1, "courseName": "Math", "taskCount": 2 }
  ]
}
```

A task is overdue when its deadline is before today and its status is not `DONE`.

Example error:

```json
{
  "message": "Validation failed",
  "fields": { "title": "Title is required" }
}
```

Errors use 400 (invalid data), 401 (not logged in), 403 (missing CSRF token),
404 (not found) and 409 (username taken).

## Deployment

The application runs locally. [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) describes how it could be put online.

## Screenshots

The tasks in the screenshots are made up.

**Login**

![Login page](docs/screenshots/login.jpg)

**Courses and new task**

![Course list and task form](docs/screenshots/courses.jpg)

**Dashboard**

![Dashboard with task numbers and progress bar](docs/screenshots/dashboard.jpg)

**Tasks filtered by course**

![Task list filtered by the Databases course](docs/screenshots/filters.jpg)

## Team

| Name | Student ID | GitHub | Responsible for |
|---|---|---|---|
| Aron Palamoottil Biju | 73706 | [vistula-team-project-73706](https://github.com/vistula-team-project-73706) | Project setup, database, accounts and login, tasks, study time, deployment files |
| Manuel Vazhakal | 74143 | [Manuel-Vazhakal-74143](https://github.com/Manuel-Vazhakal-74143) | Courses, search and filters |
| Jishnu Krishna Menon | 72987 | [jkmenon72987](https://github.com/jkmenon72987) | Dashboard, diagrams and screenshots |
