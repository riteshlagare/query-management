# Query Management System

A Spring Boot web app where users register, log in and raise support queries, and administrators review, answer and close them.

## Features

- Registration and login with BCrypt-hashed passwords (Spring Security form login)
- Two roles: `ROLE_USER` and `ROLE_ADMIN`, enforced on every `/admin/**` page
- Users raise queries with a **category** (General, Technical, Account, Billing, Other) and a **priority** (Low, Medium, High), track their status (Open, In Progress, Resolved, Closed) and read admin responses
- Users can only open their own queries (someone else's query returns 404)
- Admin dashboard with counts and a "waiting for a response" list
- Admin "Resolve Queries" page: **search** (subject or user email), **filters** (status, priority, category), **pagination**, and one-click Start / Resolve buttons
- Admin user list with enable/disable (an admin cannot disable themselves)
- Server-side validation with Bean Validation, CSRF protection on every form

## Screenshots

| Login | User dashboard |
|---|---|
| ![Login](docs/login.png) | ![Dashboard](docs/dashboard.png) |

| Raise a query | Admin: resolve queries |
|---|---|
| ![New query](docs/new-query.png) | ![Resolve queries](docs/admin-resolve-queries.png) |

## Tech stack

Java 17, Spring Boot 3.2, Spring MVC, Spring Security 6, Spring Data JPA (Hibernate), MySQL, Thymeleaf, Maven. Tests use JUnit 5, MockMvc and an in-memory H2 database.

## Run it

1. Install Java 17+, Maven and MySQL.
2. The app defaults to MySQL user `root` with password `root` (change with `DB_USERNAME` and `DB_PASSWORD` if yours differ). The database `query_management` is created automatically:

   ```bash
   export DB_PASSWORD=your_mysql_password   # only if your password is not "root"
   mvn spring-boot:run
   ```

3. Open http://localhost:8080

Optional environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`.

A demo admin is created on first start (`admin@example.com` / `admin123`). Change it with `ADMIN_EMAIL` and `ADMIN_PASSWORD` for anything beyond local use.

## Run the tests

```bash
mvn test
```

## Project structure

```
com.querymanagement
├── config        SecurityConfig, DataInitializer (roles + demo admin)
├── controller    Auth, Dashboard, Query (user), Admin
├── service       UserService, QueryService, CustomUserDetailsService
├── repository    Spring Data JPA interfaces
├── model         User, Role, UserQuery, QueryStatus
├── dto           Form objects with validation rules
└── exception     EmailAlreadyExistsException, ResourceNotFoundException
```

## Design notes

- Layered architecture: controller, service, repository, with form classes (DTOs) separate from entities.
- Search and filtering use JPA `Specification`, so every filter is optional and they combine in one query. Results are paged with `Pageable`.
- Passwords are hashed with BCrypt; admin credentials come from configuration, not source code.
- Tests: service tests (registration, duplicates, ownership, search, paging, stats) and MockMvc security tests (redirects, 403 for non-admins, real form login).

See `WALKTHROUGH.md` for a step-by-step explanation of how a request flows through the code.
