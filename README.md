# EastsCloud Control Backend

Spring Boot backend for EastsCloud Control platform.

## Current API base

- `/api/eastscloud-control`

Main endpoints:
- `POST /login`
- `POST /register`
- `POST /check`
- `POST /import`
- `GET /allControlCodes`
- `GET /chatgpt`
- `POST /changePassword`

## Run

```bash
# Java 8+ and Maven required
mvn spring-boot:run
```

Or run packaged jar:

```bash
java -jar target/eastscloud-control-backend.jar
```

## Configuration

Use env vars (recommended):

- `EASTSCLOUD_DB_URL`
- `EASTSCLOUD_DB_USER`
- `EASTSCLOUD_DB_PASS`
- `PORT`

Template config is at:

- `src/main/resources/application.example.properties`

## Database migration

Initial rename/migration helper script:

- `sql/001_rename_to_eastscloud_control.sql`
