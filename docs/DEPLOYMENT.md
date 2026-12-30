# Deployment

The application runs as one Docker container and needs one PostgreSQL database.
Any host that supports a Dockerfile works, for example Render for the application
and Neon or Supabase for the database. Check the current limits of the free plan first:
the application and database must stay online until the final grade is awarded.

1. Create a PostgreSQL database and copy its host, database name, username and password.
2. Create a web service from this GitHub repository and choose **Docker**.
3. Set these environment variables in the hosting panel, never in the repository:

   | Name | Value |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://HOST:5432/DATABASE?sslmode=require` |
   | `DB_USERNAME` | database username |
   | `DB_PASSWORD` | database password |
   | `COOKIE_SECURE` | `true` |

   `DB_URL` must start with `jdbc:postgresql://` and must not contain the username or password.
   `PORT` is usually set by the host.
4. Set the health check path to `/api/health`.
5. Deploy. The tables are created automatically on the first start.
6. Open the public address, create an account, add a task and refresh the page.
7. Put the public address in `README.md` and in the Platon submission.
