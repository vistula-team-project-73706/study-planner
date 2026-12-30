# Deployment

The application is not deployed publicly at the moment. This is an optional way to put it online,
with the application on Render (Docker) and the PostgreSQL database on Neon.

1. In Neon, create a project in a European region if one is offered. Open **Connect**,
   turn connection pooling off and note the host, database, username and password.
2. In Render, choose **New > Blueprint** and select this repository.
   Render reads the settings from `render.yaml`.
3. Enter the values below in Render. Never put them in the repository.

   | Name | Value |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://HOST/DATABASE?sslmode=require` |
   | `DB_USERNAME` | database username |
   | `DB_PASSWORD` | database password |

   `DB_URL` must not contain the username or password.
4. Deploy. Flyway creates the tables on the first start.
5. Open the public address, create an account, add a task and refresh the page.

On the free plan the application sleeps after 15 minutes without visitors.
The next visit wakes it up, which takes a minute or more.
