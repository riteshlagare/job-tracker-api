# Walkthrough: how Job Tracker API works

## 1. How is this different from the Query Management project?

Query Management is a server-rendered website: Thymeleaf pages, a login form and a session cookie.
Job Tracker is a **REST API**: it returns JSON, has no pages, and any client (Swagger, Postman, a React app, a mobile app) can use it. Because there is no session, every request proves who it is with a **JWT**.

## 2. What is a JWT?

A JWT (JSON Web Token) is a signed string with three parts: `header.payload.signature`.

- **Payload** (claims): here, the user's email as `sub` (subject), plus `iat` (issued at) and `exp` (expires).
- **Signature**: made with a secret key only the server knows. If anyone changes the payload, the signature no longer matches.
- It is **signed, not encrypted**: anyone can read the payload, so never put passwords in it.

## 3. The login flow (follow it in the code)

1. `POST /api/auth/login` hits `AuthController.login` and `@Valid` checks the body.
2. `AuthService.login` calls `authenticationManager.authenticate(...)`. Spring Security uses `CustomUserDetailsService` to load the user and BCrypt to compare passwords. A wrong password throws `BadCredentialsException`, which `GlobalExceptionHandler` turns into 401.
3. On success `JwtService.generateToken(email)` creates the token and it is returned in `AuthResponse`.

## 4. The "every request" flow

1. The client sends `Authorization: Bearer <token>`.
2. `JwtAuthenticationFilter` (runs before Spring's normal login filter) reads the header and asks `JwtService` to verify the signature and expiry.
3. If valid, it loads the user and puts an `Authentication` into the `SecurityContext`, which means "this request is logged in as X".
4. `SecurityConfig` rules decide: `/api/auth/**` and Swagger are public; everything else needs a logged-in user.
5. With no or a bad token the filter does nothing, so Spring Security rejects the request, and `JsonAuthenticationEntryPoint` answers a JSON 401.
6. The controller receives the user via `@AuthenticationPrincipal UserDetails` and passes the email to the service.

## 5. Why is CSRF disabled here?

CSRF attacks rely on the browser **automatically sending a cookie**. This API uses no cookies: the token is sent manually in a header, so a malicious site cannot make the browser attach it. (Query Management uses cookies, so it keeps CSRF protection on.)

## 6. Stateless sessions

`SessionCreationPolicy.STATELESS` tells Spring not to create an HTTP session. Each request carries everything the server needs, which makes the API easy to scale across several servers.

## 7. Ownership and security of data

`ApplicationService.findOwned` loads an application by `id AND user`. If the application belongs to someone else, the result is "not found" (404), the same as a missing id. Nobody can discover other users' data by guessing ids.

## 8. Search, filter and paging

`ApplicationService.search` builds a JPA `Specification` with optional conditions (the user, status, text) and calls `findAll(spec, pageable)`. `PageResponse` is a small, stable JSON shape for the page (`content`, `page`, `size`, `totalElements`, `totalPages`). The page size is capped at 50 so a client cannot ask for a million rows.

## 9. Consistent errors

`GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to HTTP codes:

| Situation | Code |
|---|---|
| Validation failed (`@Valid`) | 400 with `fieldErrors` |
| Bad JSON or unknown enum value | 400 |
| Missing/invalid token or wrong password | 401 |
| Not found or not yours | 404 |
| Email already registered | 409 |
| Anything unexpected | 500 (logged, no stack trace to the client) |

## 10. Records for DTOs

Request and response classes are Java `record`s: short, immutable, and they work with Bean Validation (`@NotBlank`, `@Size`) and Jackson. The entities are never returned directly, so internal fields (like the password hash) can never leak.

## 11. Tests

- `JwtServiceTest`: pure unit tests (valid, expired, wrong secret, garbage).
- `ApiIntegrationTest`: boots the whole app with H2 and calls the real endpoints through MockMvc: 401 without token, register/login, validation errors, CRUD, ownership, search/paging, stats.

## 12. Interview questions you should be able to answer

1. **What is the difference between session-based and JWT authentication?** Session: the server stores state and the client holds a cookie id. JWT: the client holds a signed token and the server stores nothing.
2. **What is inside a JWT? Is it encrypted?** Header, payload, signature. It is signed, not encrypted.
3. **How does the server know a token is genuine?** It recomputes the signature with its secret key and checks the expiry.
4. **What happens if someone steals a token?** They can act as the user until it expires. So: HTTPS only, short expiry, and (in bigger systems) refresh tokens and revocation.
5. **Where is the secret stored?** In configuration (`JWT_SECRET` environment variable), never in the source code in production.
6. **Why is CSRF disabled?** No cookies are used; see section 5.
7. **What does `OncePerRequestFilter` do?** Guarantees the filter runs once per request.
8. **What does `STATELESS` mean?** No HTTP session is created or used.
9. **Why return 404 instead of 403 for another user's data?** It does not reveal that the record exists.
10. **How do you hash passwords?** BCrypt (slow, salted).
11. **Why use a global exception handler?** One place, consistent JSON, no stack traces leaked.
12. **How did you implement search and pagination?** JPA Specification plus `Pageable`; capped page size.
13. **Why DTOs / records instead of entities in responses?** Control exactly what is exposed; avoids leaking the password hash.
14. **How do you document the API?** springdoc-openapi generates OpenAPI JSON and Swagger UI; the Authorize button accepts the JWT.
15. **How would you add roles (admin)?** Store roles on the user, put authorities in `UserDetails`, then use `hasRole("ADMIN")` rules or `@PreAuthorize`.
16. **How would you log users out?** Delete the token on the client. To revoke on the server you need a token blacklist or short-lived tokens with refresh tokens.
17. **What does Docker Compose give you here?** One command starts MySQL and the API with the right wiring (health check so the API waits for MySQL).

## 13. Try it yourself

- Add a `deadline` or `interviewDate` field and a filter for upcoming interviews.
- Add refresh tokens.
- Build a small React page that calls this API (once you have studied React).
