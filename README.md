# Job Tracker API

A REST API for tracking your job applications, secured with JWT. Register, log in, then add, update, search and filter your applications. Every user sees only their own data.

## Features

- Register and log in; the API returns a **JWT** that is sent as `Authorization: Bearer <token>`
- Stateless security with Spring Security 6 (no sessions or cookies), BCrypt password hashing
- CRUD for job applications (company, position, status, location, job URL, notes, applied date)
- Status flow: `APPLIED`, `INTERVIEW`, `OFFER`, `REJECTED`
- Search by company or position, filter by status, pagination (`page`, `size`)
- Stats endpoint: total applications and a count per status
- Ownership checks: another user's application returns 404
- Validation errors and all other errors come back as one consistent JSON shape
- Interactive **Swagger UI** docs
- Tests: JWT unit tests and end-to-end API tests (MockMvc + H2)
- Docker support (`docker compose up`)

## Screenshots

Swagger UI listing a user's job applications (JWT-authorized request):

![Swagger UI: list applications](docs/swagger-list-applications.png)

## Tech stack

Java 17, Spring Boot 3.2, Spring Security 6, JWT (jjwt), Spring Data JPA (Hibernate), MySQL, springdoc-openapi (Swagger UI), JUnit 5, MockMvc, Maven, Docker.

## Run it

**Option 1: locally (MySQL must be running)**

```bash
mvn spring-boot:run
```

The defaults are MySQL user `root`, password `root`, database `job_tracker` (created automatically). Override with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. In Eclipse, run `JobTrackerApplication` as a Java Application.

**Option 2: Docker (starts MySQL and the API together)**

```bash
docker compose up --build
```

Then open **http://localhost:8080/swagger-ui.html**.

> The default `JWT_SECRET` is for local development only. Set your own (a Base64 string of 32+ bytes) anywhere else.

## Try it in Swagger UI

1. Open `POST /api/auth/register`, click **Try it out**, send a name, email and password (8+ characters).
2. Copy the `token` from the response.
3. Click **Authorize** (top right), paste the token, and confirm.
4. Now use `POST /api/applications` to add an application, then `GET /api/applications` to list them.

## Endpoints

| Method | Path | Auth | What it does |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create an account, returns a JWT |
| POST | `/api/auth/login` | public | Log in, returns a JWT |
| GET | `/api/applications?q=&status=&page=&size=` | JWT | Search, filter and page your applications |
| GET | `/api/applications/stats` | JWT | Totals and counts per status |
| GET | `/api/applications/{id}` | JWT | One application |
| POST | `/api/applications` | JWT | Add an application |
| PUT | `/api/applications/{id}` | JWT | Update an application |
| DELETE | `/api/applications/{id}` | JWT | Delete an application |

Error format (same everywhere):

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": { "company": "Company is required" },
  "timestamp": "2026-12-06T12:00:00Z"
}
```

## Run the tests

```bash
mvn test
```

## Project structure

```
com.jobtracker
├── config       SecurityConfig, OpenApiConfig
├── controller   AuthController, ApplicationController
├── service      AuthService, ApplicationService
├── security     JwtService, JwtAuthenticationFilter, CustomUserDetailsService, JsonAuthenticationEntryPoint
├── repository   Spring Data JPA interfaces
├── model        User, JobApplication, ApplicationStatus
├── dto          Request/response records (validation lives here)
└── exception    GlobalExceptionHandler and custom exceptions
```

See `WALKTHROUGH.md` for a step-by-step explanation and interview questions.
