# Walkthrough: how this project works

Read this top to bottom, then open each file mentioned. The goal is that you can explain every part in an interview.

## 1. The big picture

A browser sends a request. It travels through layers, each with one job:

```
Browser -> Security filter -> Controller -> Service -> Repository -> MySQL
                                  |
                                  +-> Thymeleaf template -> HTML back to the browser
```

- **Security filter** (`SecurityConfig`): is this person logged in? Do they have the right role?
- **Controller**: receives the request, checks input, calls a service, picks the page to show.
- **Service**: holds the business rules (no duplicate emails, only the owner sees a query).
- **Repository**: talks to the database. You write only an interface; Spring Data JPA builds the SQL.
- **Model (entity)**: a Java class mapped to a table.
- **DTO**: a plain class that carries form data and its validation rules.

Why layers? Each file has one reason to change, and each can be tested alone.

## 2. Startup: what happens when you run it

1. `QueryManagementApplication` has `@SpringBootApplication`. Spring scans the package, creates all `@Service`, `@Controller` and `@Configuration` classes ("beans"), and connects them. This is **dependency injection**: a class asks for what it needs in its constructor and Spring supplies it.
2. Hibernate sees the `@Entity` classes and, because `ddl-auto=update`, creates or updates the tables.
3. `DataInitializer` runs once. It makes sure `ROLE_USER` and `ROLE_ADMIN` exist and creates the demo admin if missing.

## 3. Flow A: registering

1. `GET /register` -> `AuthController.showRegistrationForm` puts an empty `UserRegistrationDto` in the model and returns `"register"` (the template `register.html`).
2. The user submits the form -> `POST /register` -> `registerUser`.
   - `@Valid` runs the rules in the DTO (`@NotBlank`, `@Email`, `@Size(min=8)`). Errors land in `BindingResult`; if any exist we show the form again with messages.
3. `UserService.registerNewUser`:
   - lowercases the email, then checks `existsByEmail`; throws `EmailAlreadyExistsException` if taken
   - hashes the password with BCrypt (never store plain text)
   - gives the user `ROLE_USER` and saves
   - `@Transactional` means all of this succeeds or none of it does
4. The controller redirects to `/login?registered`. (Redirect after POST avoids a duplicate submission if the user refreshes. This is the **Post/Redirect/Get** pattern.)

## 4. Flow B: logging in

You do not write the login logic. Spring Security does it.

1. `SecurityConfig` declares the login page `/login` and what happens on success (`/dashboard`).
2. On submit, Spring Security calls `CustomUserDetailsService.loadUserByUsername(email)`. It loads our `User` and converts it to Spring's `UserDetails` (email, hashed password, authorities such as `ROLE_ADMIN`, and a disabled flag).
3. Spring compares the typed password with the stored hash using the `BCryptPasswordEncoder` bean.
4. On success it creates a session. The `JSESSIONID` cookie identifies the user on later requests.

A disabled user (`enabled=false`) is rejected here automatically.

## 5. Flow C: raising a query

1. `GET /queries/new` shows the form (`QueryForm`: subject, description).
2. `POST /queries` -> `QueryController.createQuery` validates, finds the logged-in user via `Principal` (`principal.getName()` is the email), and calls `QueryService.createQuery`.
3. The new `UserQuery` starts as `OPEN`. `@PrePersist` in the entity sets `createdAt`.
4. We redirect to `/queries/{id}` with a flash message ("Your query has been submitted") that survives exactly one redirect.

## 6. Security details worth knowing

- **Authentication** = who are you. **Authorization** = what may you do.
- URL rules in `SecurityConfig`: public pages, `/admin/**` needs `ADMIN`, everything else needs login. `hasRole("ADMIN")` looks for the authority `ROLE_ADMIN`.
- **CSRF**: an attacker's site could make your browser POST to our app. Spring Security requires a hidden token on every POST. Thymeleaf's `th:action` adds it automatically. That is why logout is a small POST form, not a link.
- **Ownership check**: `QueryService.getQueryForUser` compares the query's owner with the current user. For someone else's query it throws "not found" (404), not "forbidden", so the existence of that query is not revealed. Hiding a menu link is not security; the check must be on the server.
- **Passwords**: BCrypt is a slow, salted hash. Two identical passwords produce different hashes.
- Admin credentials come from properties/environment variables, not hard-coded in source. The demo default is for local use only.

## 7. JPA / Hibernate basics used here

- `@Entity`, `@Id`, `@GeneratedValue(strategy = IDENTITY)`: a class mapped to a table with an auto-increment key.
- `@ManyToOne` (`UserQuery` -> `User`): many queries belong to one user (a `user_id` foreign key).
- `@ManyToMany` (`User` <-> `Role`) through the join table `user_roles`.
- `@Enumerated(EnumType.STRING)` stores `OPEN` rather than `0`, so reordering the enum later cannot corrupt data.
- Derived queries: `findByUserOrderByCreatedAtDesc` is turned into SQL purely from the method name.
- `spring.jpa.open-in-view=false`: the database session closes after the service method. That is why associations used by templates are loaded eagerly here. In a larger app you would use fetch joins or DTOs.

## 8. Things I deliberately fixed from the original registration project

- Repository methods with no matching fields (they would crash at startup) were removed.
- Added a proper `UserDetailsService` so login reads from the database.
- DB password and admin account moved out of the source into configuration.
- Removed Lombok and duplicate constructors, plus the dead forgot-password/email code that did nothing.
- Added validation, role checks, tests, and a Maven-correct `.gitignore`.

## 9. Interview questions you should be able to answer

1. **What does `@SpringBootApplication` do?** Combines `@Configuration`, `@EnableAutoConfiguration` and `@ComponentScan`.
2. **What is dependency injection? Why constructor injection?** Spring supplies the objects a class needs. Constructor injection makes dependencies explicit, allows `final` fields and easy testing.
3. **Controller vs Service vs Repository?** Web layer / business rules / data access.
4. **Why a DTO instead of binding the entity?** Prevents users from setting fields like `roles` or `enabled` by crafting a request, and keeps validation rules per form.
5. **How is the password stored?** BCrypt hash with salt, never plain text.
6. **How does login work?** See section 4: `UserDetailsService` + `PasswordEncoder` + session.
7. **What is CSRF and how is it handled?** See section 6.
8. **How do you stop user A reading user B's query?** Ownership check in the service; return 404.
9. **What does `@Transactional` do?** Runs the method in one database transaction: commit on success, roll back on a runtime exception. `readOnly = true` for reads.
10. **`ddl-auto=update` in production?** No. Use migrations (Flyway/Liquibase). It is fine for a demo.
11. **How do derived query methods work?** Spring Data parses the method name into a query.
12. **Why redirect after a POST?** Avoids duplicate form submissions on refresh.
13. **`@ManyToOne` vs `@ManyToMany`?** Foreign key column vs a join table.
14. **What would you improve next?** Pagination, email notifications, Flyway migrations, a REST API with JWT, Docker, Testcontainers with MySQL.
15. **How did you test it?** Service tests against H2 (registration, duplicates, ownership, stats) and MockMvc tests for security (redirect when logged out, 403 for non-admin, real form login).

## 10a. Search, filters and paging (the newest part)

Open `QueryService.search(...)`.

- A `Specification<UserQuery>` is a reusable "WHERE clause" built in code. We add one condition per filter only if the user supplied it (status, priority, category, owner, text), then combine them with AND. Not supplied means ignored. This is why one method covers the user page and the admin page: the user page passes `owner`, the admin page passes `null`.
- Text search lowercases both sides and uses `LIKE '%text%'` on the subject and on the author's email.
- `UserQueryRepository` extends `JpaSpecificationExecutor`, which gives `findAll(spec, pageable)`.
- `Pageable` (`PageRequest.of(page, 10, Sort.by("createdAt").descending())`) adds LIMIT/OFFSET and sorting. The returned `Page` also knows the total count, so the template can show "Page 2 of 5".
- Controllers read `?q=...&status=...&page=...` with `@RequestParam`. Empty values become `null`, so the filters are skipped.
- Quick actions (Start, Resolve) are small POST forms to `/admin/queries/{id}/status`. They are POSTs, not links, because they change data (and are CSRF protected).

Extra interview questions:

16. **How did you implement search and filtering?** JPA Specifications: optional predicates combined with AND.
17. **Why Specification instead of one repository method per combination?** 5 optional filters would need dozens of methods. A Specification stays one method.
18. **How does pagination work in Spring Data?** `Pageable` in, `Page` out. It runs a data query with LIMIT/OFFSET and a count query.
19. **Why are old rows safe after adding priority and category?** The columns are nullable and the getters return a default (Medium / General) for old rows. `ddl-auto=update` adds the columns without breaking existing data.
20. **Why POST for "Resolve"?** GET must not change data. POST also carries the CSRF token.

## 10. Try it yourself (best way to learn)

- Add a "priority" field (LOW/MEDIUM/HIGH) to a query: entity -> form -> service -> templates -> test.
- Add pagination to the admin query list using `Pageable`.
- Let users close their own resolved queries.
