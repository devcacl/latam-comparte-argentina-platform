# Latam Comparte Argentina Platform

Spring Boot platform for the Argentina implementation of Latam Comparte: the
foundation's public website plus a private admin panel to manage its content.

## Features

### Public site (Spanish)

- **Landing page** (`/`): programs, history, impact, featured testimonies,
  featured news and a contact form.
- **News** (`/noticias`): every published article, newest first, with text
  search, category filters and pagination. Each article has its own page
  (`/noticias/{id}`). Drafts and articles scheduled for a future date are not
  visible until they are published.
- **Testimonies** (`/testimonios`): all active testimonies, featured first,
  with pagination.
- **Contact** (`/contacto/view`): request form for companies, the EDIFICA
  program and shows/conferences. After sending, visitors land on a
  confirmation page (`/contacto/gracias`).
- **Error pages**: branded 403, 404 and 5xx pages instead of the default
  Spring error page.

### Admin panel (`/admin`, administrators only)

- **Login** at `/login`; logout from the sidebar.
- **Dashboard** with counters and recent activity.
- **News**: create, edit, delete, filter and paginate; detail page with
  publish/unpublish and feature/unfeature actions; cover image upload.
- **Testimonies**: create, edit, delete, filter and paginate; detail page with
  show/hide and feature actions; photo upload.
- **Contact requests**: list, filter and paginate; opening a request marks it
  as read; detail page to mark it attended, reply by email, edit or delete.
- **Users**: create, edit, delete, activate/deactivate and paginate.
  Passwords are stored as BCrypt hashes. An admin cannot deactivate, demote or
  delete their own account.

All forms are protected with CSRF tokens, deletes use POST requests, and
validation messages are shown in Spanish.

## Tech Stack

- Java 17
- Spring Boot 4 (Spring MVC, Spring Security, Spring Data JPA, Validation)
- Thymeleaf with Tailwind CSS (CDN)
- PostgreSQL (runtime), H2 (tests only)
- imgbb for image hosting
- Maven Wrapper

## Requirements

- JDK 17 or newer
- PostgreSQL to run the application
- An imgbb API key if you want to upload images from the admin panel

## Getting Started

Set the environment variables listed in [Configuration](#configuration)
(at least the database ones), then run:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The app starts on <http://localhost:8081>. To get into the admin panel the
first time, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` before starting: an
administrator with those credentials is created if no user with that email
exists yet. Existing users are never modified.

### Tests

```bash
./mvnw verify
```

Tests run against an in-memory H2 database (configured in
`src/test/resources/application.properties`), so they need neither PostgreSQL
nor Docker. GitHub Actions runs the same command on every push and pull
request (`.github/workflows/ci.yml`).

## Project Structure

```text
src/main/java       Application source code (controllers, services, entities)
src/main/resources  Configuration, Thymeleaf templates and static assets
src/test/java       Automated tests
src/test/resources  Test configuration (H2)
Dockerfile          Container image for deployment
render.yaml         Render Blueprint (free Docker web service)
```

## Configuration

All settings live in `src/main/resources/application.properties` and read
their values from environment variables. Never commit real credentials.

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `DB_URL` | yes | `jdbc:postgresql://localhost:5432/db_argentinaComparte?sslmode=require` | JDBC URL of the PostgreSQL database |
| `DB_USERNAME` | yes | `user_java` | Database user |
| `DB_PASSWORD` | yes | *(empty)* | Database password |
| `IMGBB_API_KEY` | for uploads | *(empty)* | imgbb key used to upload news and testimony images |
| `ADMIN_EMAIL` | first run | *(empty)* | Email of the first administrator to create |
| `ADMIN_PASSWORD` | first run | *(empty)* | Password of that administrator (8 to 72 characters) |
| `PORT` | no | — | Port chosen by the hosting platform; takes precedence over `SERVER_PORT` |
| `SERVER_PORT` | no | `8081` | Port for local runs |
| `JPA_SHOW_SQL` | no | `false` | Set to `true` to log every SQL statement while developing |
| `FORWARD_HEADERS_STRATEGY` | no | `native` | Trust `X-Forwarded-*` headers from the platform's HTTPS proxy; use `none` if the app is exposed directly |

The database schema is created and updated automatically by Hibernate
(`spring.jpa.hibernate.ddl-auto=update`).

## Deploy

The repository includes a multi-stage `Dockerfile` (Temurin 17). Any host
that builds from a Dockerfile works (Render, Railway, Fly.io, Google Cloud
Run, a VPS with Docker, ...).

1. Create a PostgreSQL database and note its JDBC URL, user and password.
2. Create the service from this repository using the `Dockerfile`.
3. Set the environment variables:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
   - `IMGBB_API_KEY`
   - `ADMIN_EMAIL`, `ADMIN_PASSWORD` for the first deploy (you can remove
     them once you have logged in and changed the password)
   - `PORT` is usually set by the platform; if not, set it or keep `8081`.
4. Deploy, open `/login` and sign in with the admin credentials.

To try the image locally:

```bash
docker build -t latam-comparte-argentina .
docker run --rm -p 8081:8081 \
  -e DB_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... \
  -e IMGBB_API_KEY=... -e ADMIN_EMAIL=... -e ADMIN_PASSWORD=... \
  latam-comparte-argentina
```

### Deploy on Render + Neon (free)

The repository includes a Render Blueprint (`render.yaml`): one free Docker
web service with a health check on `/login`.

1. **Neon**: create a project (pick the AWS US West 2 / Oregon region, the
   same as the Render service). In **Connect**, copy the connection string. It
   looks like
   `postgresql://<user>:<password>@<host>/<database>?sslmode=require&channel_binding=require`.
2. Split it into the three database variables:
   - `DB_URL` = `jdbc:postgresql://<host>/<database>?sslmode=require`
     (put `jdbc:` in front and remove `<user>:<password>@`; the query string
     can stay as is).
   - `DB_USERNAME` = `<user>`
   - `DB_PASSWORD` = `<password>`
3. **Render**: **New > Blueprint**, connect the GitHub repository and pick the
   branch to deploy.
4. Fill in the variables Render asks for: `DB_URL`, `DB_USERNAME`,
   `DB_PASSWORD`, `IMGBB_API_KEY`, `ADMIN_EMAIL` and `ADMIN_PASSWORD`. `PORT`,
   the proxy headers and the JVM memory flags are already handled.
5. Click **Apply** and wait for the Docker build and the first start (several
   minutes on the free plan). Then open `https://<service>.onrender.com/login`
   and sign in with the admin credentials.

Free plan limits: the service sleeps after 15 minutes without traffic and the
next request takes about a minute to wake it up; Neon's free compute also
suspends when idle and resumes on the next query.

### Before going live

- Replace the placeholder phone number and email in the site footer
  (`templates/layout/userLayout.html`, marked with `TODO(contenido)`) and the
  landing texts that still mention "Colombia Comparte".
- Accounts created before passwords were hashed still sign in with their old
  password; it is converted to a BCrypt hash on their next successful login.
