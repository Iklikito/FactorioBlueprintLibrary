# Factorio Blueprint Library

Spring Boot REST API where players share Factorio blueprint strings, review them and like them.
Spring Boot oral midterm project. Plain Java (no Lombok), Spring Data JPA, H2 in file mode.

## 1. Setup and run

Requirements: JDK 17+ and Maven 3.9+ (or import the project into IntelliJ/Eclipse as a Maven project).

```bash
mvn spring-boot:run
# or
mvn clean package && java -jar target/blueprint-library-1.0.0.jar
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html` (OpenAPI JSON at `/v3/api-docs`). Click **Authorize** and enter e.g. `alice` / `password123`.
- H2 console: `http://localhost:8080/h2-console`
  JDBC URL `jdbc:h2:file:./data/blueprints`, user `sa`, empty password.
- Database files are created in `./data/`, uploaded files in `./uploads/` (both git-ignored). Delete these folders to reset everything.
- On the first start two demo users are seeded (`alice` id 1, `bob` id 2, password `password123` for both) plus three posts and one review.

Boot 4 notes: the starters are modular (`spring-boot-starter-webmvc` instead of `-web`, and the H2 console needs the separate `spring-boot-h2console` module). JSON uses Jackson 3; our DTOs are plain records so nothing special was needed.

## 2. Project structure and design rationale

```
com.beans.blueprints
├── controller/   HTTP layer: @RestController, @RequestMapping, @Valid, status codes
├── service/      business rules, ownership checks, transactions, DTO mapping
├── repository/   Spring Data JPA interfaces (@Repository)
├── entity/       JPA entities (User, Post, Review, Media, Category enum)
├── dto/          records exposed to clients (requests + responses)
├── exception/    custom exceptions + @RestControllerAdvice
├── security/     UserDetails from the database, 401/403 handling
├── logging/      request log filter, login audit events, LogSafe
├── i18n/         Messages helper, locale resolver
└── config/       @Configuration (security rules, OpenAPI, PasswordEncoder, storage) + seed data
```

**Why layers?** Each layer has one job and only talks to the one below it: controller → service → repository → database. Controllers never touch repositories; repositories contain no business rules. This makes each part testable and replaceable.

**Entity layer.** Four entities: `User`, `Post`, `Review`, `Media`.
- `@ManyToOne` / `@OneToMany`: User→Post, User→Review, Post→Review, Post→Media. The `@ManyToOne` side owns the foreign key (`author_id`, `post_id`).
- `@ManyToMany`: Post↔User and Review↔User for likes, via join tables `post_likes` / `review_likes`. Using a `Set` plus the join table's composite key guarantees **one like per user**.
- Everything is `FetchType.LAZY`: nothing is loaded until needed (avoids loading half the database for one request).
- `blueprintString` is a `@Lob` (CLOB) because blueprint strings can be hundreds of KB.
- `likeCount` is **denormalized**: a plain column kept in sync with `likedBy.size()` inside the transactional like/unlike methods. Trade-off: reads, sorting and `minLikes` filtering become trivial (`ORDER BY like_count`, `WHERE like_count >= ?`) instead of a `GROUP BY COUNT` join; the price is that writes must keep the two in sync (done in one transaction) and the redundancy can drift if someone edits the DB by hand.
- `category` uses `@Enumerated(EnumType.STRING)`, so reordering the enum cannot corrupt data.

**Repository layer.** Extend `JpaRepository`, so CRUD, paging and sorting come for free.
- Method-name queries: `existsByUsername`, `findByEmail`, `findByCategoryAndAuthorUsername`, `findByPostId(Pageable)`.
- Custom `@Query` #1: the post search. Every filter is optional (`(p.category = :category OR :category IS NULL) AND ...`), so one query serves any combination of filters, and the `Pageable` adds `LIMIT/OFFSET/ORDER BY`. The typed comparison is written before `IS NULL` so Hibernate can infer the parameter type when it is null.
- Custom `@Query` #2: posts per category (`GROUP BY`), returned through an interface projection.
- `@EntityGraph(attributePaths = "author")` loads authors together with a page, avoiding the N+1 problem when mapping to DTOs.

**Service layer.** Business rules live here: uniqueness checks, ownership checks (`post.author.id == caller id`), like toggling, file handling.
- `@Transactional` on every method that writes, `@Transactional(readOnly = true)` on reads. Each business operation is atomic (all or nothing), and read-only lets Hibernate skip dirty checking.
- Update methods do not call `save()`: the entity is managed, so dirty checking issues the `UPDATE` on commit.
- Services return DTOs. Mapping happens **inside** the transaction because lazy fields can only be read while the persistence context is open (`spring.jpa.open-in-view=false`).
- Like/unlike are idempotent: `Set.add` returns `false` if the user already liked it, so repeating the call changes nothing.

**Controller layer.** Thin: bind HTTP to a service call. `@PathVariable` (ids), `@RequestParam` (filters, file), `@RequestBody` (JSON) with `@Valid`, `@AuthenticationPrincipal` for the caller, `Pageable` for paging/sorting.

**DTOs (records).** Entities are never returned: that would leak the password hash, produce infinite recursion (Post→Review→Post...), trigger lazy-loading errors, and tie the public API to the database schema. List endpoints return `PostSummaryResponse` without the (possibly huge) blueprint string. Bean-validation annotations sit on the request records.

**Exceptions.** `GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to JSON errors: 400 validation/bad input, 401 missing/wrong credentials, 403 not your post/review, 404 missing entity, 409 duplicate username/email, 413 file too large.

**File upload.** `FileStorageService` is the only class that touches the disk. It rejects empty files and non-allowed content types (png, jpg, mp4, webm), saves under a server-generated `UUID.ext` name (no collisions, no path traversal because the client's file name is never used as a path), checks the resolved path stays inside the upload directory, and the `Media` row stores the original name, stored name, type and size. If the DB transaction rolls back, the file is removed; when a post is deleted, its files are removed after the commit.

**Constructor injection everywhere**: fields are `final`, no `@Autowired` field injection anywhere.

### Security

- **HTTP Basic, stateless.** Every protected request carries the credentials; the server keeps no session. There is therefore **no logout endpoint**: the client just stops sending the header. Basic only encodes the password, so a real deployment needs HTTPS.
- **CSRF disabled.** CSRF abuses credentials the browser attaches automatically, such as session cookies; this API uses none, and the web page adds the header itself.
- **Database users.** `DatabaseUserDetailsService` loads a user by username; Spring Security checks the password with BCrypt.
- **Authentication vs ownership.** `SecurityConfig` decides whether you must be logged in; the services decide whether the post/review is yours (403). The caller id comes from the authenticated principal, never from the request.
- **401/403 as JSON.** Security filters run before controllers, so `SecurityErrorHandler` forwards their exceptions to `GlobalExceptionHandler`.
- **Public:** reading posts, reviews, media and usernames; registering; Swagger UI. The H2 console is left open for development (local connections only by default).
- **Account deletion** removes the user's posts, reviews, likes and files in one transaction and corrects like counts.
- **JSON only** applies to API data. File upload stays `multipart/form-data` and download returns the raw bytes, avoiding Base64 overhead and keeping video seeking.

### Logging

- **Provider:** Logback, Spring Boot's default. `logback-spring.xml` holds the configuration, and `<springProfile>` blocks pick the profile.
- **Profiles:** `dev` is the default (`spring.profiles.default=dev`): DEBUG for our code, console plus files. `prod` (`--spring.profiles.active=prod`): INFO, files, and only WARN or above on the console. `application-prod.properties` also turns the H2 console off.
- **Files** (folder set by `app.log.dir`, default `./logs`): `blueprints.log` has everything. `blueprints-error.log` has ERROR only, i.e. server errors with stack traces. Both roll daily or at 10 MB, are gzipped into `logs/archive/`, and are deleted after 30 days (90 for errors) or when the size cap is reached.
- **Pattern:** time, level, thread, request id, logger, message. The request id is also returned in the `X-Request-Id` header, so one failing call can be found in the log.
- **What is logged:** one line per API call (`RequestLoggingFilter`); create, update and delete of posts, reviews, media and accounts (services); failed logins (`AuthenticationAuditListener`); ownership violations; every handled error (`GlobalExceptionHandler`). Levels: 5xx is ERROR, 401 and 403 are WARN, other 4xx are INFO, likes and successful logins are DEBUG.
- **What is never logged:** passwords, the Authorization header, request bodies, the query string, email addresses. Client-error lines contain the exception class but not its message, because messages such as JSON parse errors can echo request content. `LogSafe` replaces control characters in usernames so they cannot forge log lines.

### Localization (i18n)

- **Languages:** Georgian (`ka`, the default) and English. Texts are in `messages.properties` (Georgian, also the fallback) and `messages_en.properties`.
- **Choosing the language:** `?lang=en` wins, otherwise the `Accept-Language` header. Without a header, or with an unsupported language such as `fr`, the answer is Georgian. `RequestLocaleResolver` does this and stores nothing between requests. Swagger UI has an Accept-Language dropdown on every operation.
- **What is translated:** validation messages (annotations use keys such as `{validation.notBlank}`; `I18nConfig` connects Bean Validation to the same files), error messages (exceptions carry a message key and arguments, and `GlobalExceptionHandler` looks the text up), and the status name in the `error` field.
- **Why exceptions carry keys, not text:** the service layer does not know the caller's language. The handler is the one place that does.
- **Why `Messages` resolves the locale itself:** a 401 is created in the security filters, before Spring MVC has chosen the locale.
- **Not translated:** log lines (so they stay searchable), the Swagger descriptions, and the web page's own labels.

### Known limitations (honest list)
- No rate limiting on login attempts, and no HTTPS in this local setup.
- The content type of an upload is the one the client claims; files are not sniffed for magic bytes.
- `likeCount` is recomputed from the set inside a transaction, but two simultaneous likes on the same post could still race; a production version would add `@Version` (optimistic locking).
- `%` and `_` in the title filter are not escaped, so they act as SQL wildcards.
- List queries load the blueprint column from the database even though summaries do not return it.
- `findByCategoryAndAuthorUsername` exists to demonstrate derived queries and is not exposed by an endpoint.

### Frontend (optional demo UI)

A single static page, `src/main/resources/static/index.html` (plain HTML/CSS/JS, no build step, no framework). Spring Boot serves anything under `static/` automatically, so after `mvn spring-boot:run` open **http://localhost:8080/**. Because the page is served by the same app, there is no CORS configuration. It only calls the REST API described below.

What it covers: search with all filters (`category`, `author`, `title`, `minLikes`), server-side sorting and paging (`sort`, `page`, `size`), per-category counts (`/api/posts/stats/categories`), create/edit/delete own posts, like/unlike, file upload and display of images/videos, paginated reviews with create/edit/like, review deletion, login and user registration. Credentials are kept in memory only, so reloading the page logs out. All user text is HTML-escaped before rendering.

Known UI limitation: the API does not say whether the caller already liked an item, so the UI shows both **Like** and **Unlike** buttons instead of one toggle.

## 3. Endpoints

Endpoints marked ✍ need HTTP Basic authentication.

| Method | Path | Notes |
|---|---|---|
| POST | `/api/users` | register, body `{username, email, password}` |
| GET | `/api/users/{id}` | public: id and username only |
| GET | `/api/profile` ✍ | your account, incl. email |
| PUT | `/api/profile` ✍ | `{username, email, password?}` |
| DELETE | `/api/profile` ✍ | delete account and content, 204 |
| GET | `/api/reviews/{id}` | |
| DELETE | `/api/reviews/{id}` ✍ | own review only, 204 |
| DELETE | `/api/media/{id}` ✍ | own post's media only, 204 |
| POST | `/api/posts` ✍ | create |
| GET | `/api/posts` | search + paging + sorting (below) |
| GET | `/api/posts/stats/categories` | post count per category (`@Query` #2) |
| GET | `/api/posts/{id}` | full post incl. blueprint string and media |
| PUT | `/api/posts/{id}` ✍ | own post only |
| DELETE | `/api/posts/{id}` ✍ | own post only, 204 |
| POST | `/api/posts/{id}/likes` ✍ | like |
| DELETE | `/api/posts/{id}/likes` ✍ | unlike |
| POST | `/api/posts/{id}/media` ✍ | multipart upload, form field `file`, own post only |
| GET | `/api/media/{id}` | streams the stored file |
| POST | `/api/posts/{id}/reviews` ✍ | |
| GET | `/api/posts/{id}/reviews` | paginated, sortable |
| PUT | `/api/reviews/{id}` ✍ | own review only |
| POST | `/api/reviews/{id}/likes` ✍ | |
| DELETE | `/api/reviews/{id}/likes` ✍ | |

**Search parameters for `GET /api/posts`** (all optional, any combination): `category` (enum name, e.g. `TRAINS`), `author` (exact username), `title` (case-insensitive contains), `minLikes`, `page` (0-based), `size` (default 10, max 100), `sort` (`property,direction`, repeatable; e.g. `likeCount,desc`, `createdAt,asc`, `title,asc`). Default sort is `createdAt,desc`. Sortable properties: posts `id, title, category, likeCount, createdAt`; reviews `id, likeCount, createdAt` (anything else gives 400).

Page responses look like `{ "content": [...], "page": 0, "size": 10, "totalElements": 3, "totalPages": 1, "last": true }`.

## 4. Example requests

Written for **Windows `cmd`** (one command per line, double quotes, inner quotes escaped with `\"`). Do not paste them into PowerShell, where `curl` is an alias for `Invoke-WebRequest`; use `cmd`, or `Invoke-RestMethod`, or the Postman collection. On Linux/macOS/Git Bash, swap the double quotes for single quotes and remove the `\"` escapes.

```bat
:: register
curl -X POST localhost:8080/api/users -H "Content-Type: application/json" -d "{\"username\":\"carol\",\"email\":\"carol@example.com\",\"password\":\"password123\"}"

:: create a post as alice
curl -X POST localhost:8080/api/posts -H "Content-Type: application/json" -u alice:password123 -d "{\"title\":\"Main bus\",\"category\":\"MALL\",\"blueprintString\":\"0eNqrVkrKKU0tKMrMK1GyUspNLS5OTE9VsiopKk0tVqoFAGbzDDs=\"}"

:: search: trains with at least 2 likes, title contains "stop", most liked first, 5 per page
:: (the URL is quoted because & is a special character in cmd)
curl "localhost:8080/api/posts?category=TRAINS&minLikes=2&title=stop&sort=likeCount,desc&page=0&size=5"

:: filter by author only
curl "localhost:8080/api/posts?author=alice"

:: like / unlike as bob
curl -X POST localhost:8080/api/posts/1/likes -u bob:password123
curl -X DELETE localhost:8080/api/posts/1/likes -u bob:password123

:: upload an image to post 1 (owner is alice); run it in the folder that contains screenshot.png
curl -X POST localhost:8080/api/posts/1/media -u alice:password123 -F "file=@screenshot.png;type=image/png"

:: download it
curl -o out.png localhost:8080/api/media/1

:: review + list reviews (paginated)
curl -X POST localhost:8080/api/posts/2/reviews -H "Content-Type: application/json" -u alice:password123 -d "{\"text\":\"Very compact, thanks!\"}"
curl "localhost:8080/api/posts/2/reviews?sort=likeCount,desc&size=5"

:: not your post -> 403
curl -X PUT localhost:8080/api/posts/1 -H "Content-Type: application/json" -u bob:password123 -d "{\"title\":\"Hijack\",\"category\":\"OTHER\",\"blueprintString\":\"0abc\"}"

:: validation error -> 400 with fieldErrors
curl -X POST localhost:8080/api/users -H "Content-Type: application/json" -d "{\"username\":\"x\",\"email\":\"not-an-email\",\"password\":\"short\"}"
```

A ready-made Postman collection covering every endpoint (including the multipart upload and the search filters) is in `postman/Factorio-Blueprint-Library.postman_collection.json`. It stores `postId`, `reviewId` and `mediaId` automatically after the create calls; for the upload request, pick a local png/jpg/mp4/webm in the `file` field.

## 5. Course requirements checklist

| Requirement | Where |
|---|---|
| Strict layered packages + stereotypes | `controller` `service` `repository` `entity` + `@RestController/@Service/@Repository/@Configuration` |
| Constructor injection only | every controller/service/seeder |
| ≥3 entities, ≥2 relationship types | 4 entities; OneToMany/ManyToOne and ManyToMany |
| JpaRepository, ≥2 derived + ≥2 `@Query` | `repository/` (4 derived, 2 `@Query`) |
| `@Transactional` on modifying methods | all service write methods |
| GET/POST/PUT/DELETE, `@PathVariable/@RequestParam/@RequestBody` | controllers |
| JSR-303 + `@Valid` | request records in `dto/`, controllers |
| Spring Security, DB users, BCrypt | `SecurityConfig`, `security/` |
| Centralized exception handling | `GlobalExceptionHandler` |
| Swagger / OpenAPI | `OpenApiConfig`, `@Operation` on controllers |
| Logging (console + rolling files, profiles) | `logback-spring.xml`, `logging/`, `application-prod.properties` |
| Localization (ka + en) | `messages*.properties`, `I18nConfig`, `i18n/` |
| Real file upload | `MediaController` + `FileStorageService` + `Media` entity |
| Pagination + sorting | `GET /api/posts`, `GET /api/posts/{id}/reviews` |

## 6. Oral exam cheat sheet

**Why `@Transactional`?** A business operation can run several SQL statements (e.g. like = update the set + update `likeCount`). A transaction makes them atomic: all commit or all roll back. It also keeps the persistence context open so managed entities are dirty-checked and lazy fields can be loaded. Reads use `readOnly = true` (no dirty checking, hint for the DB). Runtime exceptions trigger rollback by default.

**Why constructor injection, not field `@Autowired`?** Dependencies can be `final` (immutable, never null), the object can't exist half-initialized, dependencies are explicit in the signature, it works in plain unit tests without Spring (`new PostService(mockRepo, ...)`), and circular dependencies fail fast. Spring injects through the single constructor automatically.

**LAZY vs EAGER?** EAGER always loads the association with the parent (can cascade into loading huge object graphs and cause N+1); LAZY loads on first access via a proxy. Default for `@ManyToOne` is EAGER, for `@OneToMany/@ManyToMany` LAZY; we set everything to LAZY explicitly and fetch what we need (`@EntityGraph`, mapping inside the transaction). Danger of LAZY: `LazyInitializationException` outside a transaction, hence DTO mapping in services and `open-in-view=false`.

**Why the denormalized `likeCount`?** To sort and filter by likes with a plain `ORDER BY like_count` / `WHERE like_count >= ?`, instead of joining `post_likes` and `GROUP BY COUNT` for every list request. Trade-off: redundant data that must be kept in sync (done inside the transactional like/unlike methods, recomputed from the set) and a possible race under heavy concurrency (mitigation: optimistic locking/atomic SQL update).

**Why DTOs?** Don't leak internals (password hash), avoid infinite recursion and lazy-loading errors in JSON, decouple API from schema (can change one without the other), different shapes per use case (summary without the huge blueprint vs full detail), and request DTOs are where validation lives.

**Why `Set` for `likedBy`?** A set can't hold the same user twice and the join table's key enforces it in the DB too: one like per user.

**Owning side / `mappedBy`?** The side with the foreign key owns the relationship. For `Post.media` we write `mappedBy = "post"`; the real column is `media.post_id`. For `@ManyToMany` the side with `@JoinTable` owns it (Post and Review).

**What do `cascade = ALL` and `orphanRemoval` do?** Deleting a post also deletes its media rows and reviews; removing a media from `post.getMedia()` deletes the row.

**How does the optional search work?** One JPQL query with `(p.x = :x OR :x IS NULL)` per filter: a null parameter disables its condition. Blank strings are turned into `null` in the service. `Pageable` adds paging and sorting; Spring runs a second `COUNT` query for `totalElements`.

**Derived queries vs `@Query`?** Derived: Spring parses the method name (`findByCategoryAndAuthorUsername`) into JPQL; good for simple conditions. `@Query`: explicit JPQL for anything more complex (optional filters, `GROUP BY`).

**How is the upload kept safe?** Allow-list of content types, server-generated UUID name (no collisions, no path traversal), resolved path checked to stay inside the upload dir, size limits in `application.properties`, DB row stores the metadata, file removed if the transaction rolls back.

**How does authentication work?** The Basic auth filter reads the `Authorization` header, `DatabaseUserDetailsService` loads the user, BCrypt compares the password, and the resulting `AppUserDetails` is injected with `@AuthenticationPrincipal`.

**How does the language get chosen?** `RequestLocaleResolver`: `?lang`, then `Accept-Language`, then Georgian. The same locale is used for validation messages and error texts.

**Why can't the exception handler just use the exception message?** The exception only holds a key. The handler translates it using the request's language.

**Why log request ids?** They tie every line of one request together, even when requests overlap.

**What must never reach a log?** Passwords, tokens, the Authorization header, request bodies. See the Logging section.

**401 vs 403?** 401: we don't know who you are (no or wrong credentials). 403: we know, but this isn't yours.

**Why BCrypt?** Salted (same password → different hash) and deliberately slow (adaptive cost factor), which makes brute force expensive. Never store plain or fast-hashed (MD5/SHA) passwords.

**Where is the 403/404/400 produced?** Services throw custom exceptions (`ForbiddenException`, `ResourceNotFoundException`...), validation throws `MethodArgumentNotValidException`; `GlobalExceptionHandler` (`@RestControllerAdvice`) turns them into JSON with the right status.

**What changed in Spring Boot 4?** Modular starters (`spring-boot-starter-webmvc`, separate `spring-boot-h2console` module) and Jackson 3 (`tools.jackson` packages; annotations keep `com.fasterxml.jackson.annotation`).
