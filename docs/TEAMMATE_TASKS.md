# Task split

| Person | Parts |
|---|---|
| Manuel | Fix the courses page, then Part 2 |
| Jishnu | Parts 3 and 4 |

Manuel and Jishnu can work at the same time. Use one branch and one Pull Request for each part.
The `task` package is a good example to follow for every step.

## Before you start

1. Clone the repository and run the application (see `README.md`).
2. Run the tests with `./mvnw test`. They should all pass.
3. Before each part:

   ```bash
   git switch main
   git pull
   git switch -c feature/courses
   ```

## Part 1: Courses (`feature/courses`) - Manuel

The backend is finished. The page still needs a fix on the branch `fix/courses-page`:
`resetCourseForm()` and `loadCourses()` are missing in `app.js`, together with the code that
saves, edits and deletes courses and fills the course list in the task form.

1. Create `V3__create_courses.sql` next to `V1` and `V2`. Never change `V1` or `V2`.
   - Table `courses`: `id`, `user_id`, `name` (required, up to 100 characters).
   - Add an optional column `course_id` to `tasks`, with `ON DELETE SET NULL`.
2. Create a `course` package with the same kinds of classes as the `task` package.
3. Add `GET`, `POST`, `PUT` and `DELETE` for `/api/courses`.
4. Users must see only their own courses. Copy the idea of `findByIdAndUserUsername`.
5. Add an optional `courseId` to `TaskRequest` and `TaskResponse`.
   Check that the course belongs to the logged-in user.
6. On the page, add a small course form and a course list in the task form.
   In `app.js`, send `courseId` when saving and fill it in `editTask`.
7. Test: create, edit, delete, empty name, and another user's course.

## Part 2: Search and filters (`feature/filters`) - Manuel

1. Let `GET /api/tasks` accept optional `search`, `status` and `courseId`.
   Example: `/api/tasks?search=report&status=TODO`
2. Add the conditions to the query in `TaskRepository`.
3. Add a search field and two lists above the tasks.
4. Test each filter, two filters together, and a search with no results.

## Part 3: Dashboard (`feature/dashboard`) - Jishnu

1. Add `GET /api/dashboard`. It returns the number of all, finished and overdue tasks,
   and the number of tasks in each course.
2. Use SQL `COUNT` and `GROUP BY` instead of counting in Java.
3. Show the numbers and a progress bar above the tasks.
4. Test a user with no tasks and a user with finished and overdue tasks.

## Part 4: Documentation (`docs/final`) - Jishnu

1. Add an architecture diagram: browser → REST API → service → repository → PostgreSQL.
2. Add a database diagram with users, courses and tasks.
3. Add screenshots of the finished application to `docs/screenshots` when all parts are merged.
4. Everyone adds their own endpoints and describes their own work in `README.md`.

## Finish each part

```bash
./mvnw test
git add .
git commit -m "Add courses"
git push -u origin feature/courses
```

Then open a Pull Request on GitHub and ask a teammate to test and merge it.
Do not merge your own Pull Request.

## Prepare for the defence

Read the login and task code too. Practise adding a field to a task: migration, entity,
request, response, service, page and test.
