# Project structure and security flow

## Source layout

All packages are under `com.stream.stream`.

| Package | Responsibility |
| --- | --- |
| `auth` | Registration, login, user entity and repository, and request DTOs. |
| `info` | Info endpoints, business logic, DTOs, entity, and repositories. |
| `error` | Error responses, exception handling, and error-log persistence. |
| `security.authentication` | JWT encoder, decoder, and password encoder configuration. |
| `security.authorization` | User and permission extraction and service access checks. |
| `security.web` | Spring Security filter-chain configuration and 401 entry point. |
| `security.ratelimit` | Rate-limit filter and its configuration. |
| `security.policy` | `SecOps` annotation and its aspect. |
| `security.legacy` | Older authentication classes retained for reference; they are not registered in the current security chain. |
| `shared` | Shared responses, caching configuration, audit annotation, and common models. |

Each feature groups its controller, service, repository, entity, and DTOs in
subpackages. Configuration lives in `src/main/resources`; tests live under
`src/test/java` and use corresponding feature packages where practical.

## Registration and login

1. `AuthController` receives a registration request. `RegisterRequest` validates
   the name, email, and password. `AuthService` hashes the password and saves a
   `USER` through `UserRepo`. Registration does not grant service permissions.
2. For login, `AuthController` passes the email and password to `AuthService`.
   After verification, the service issues a one-hour JWT with the user's ID,
   role, and, when present, `super_permission`.
3. `TokenConfig` configures the password encoder and JWT signing and verification.
   The key is supplied through `JWT_SECRET` as a Base64-encoded random 32-byte
   key. Generate one with `openssl rand -base64 32`, keep it private, and use
   the same key across restarts and instances. Rotating it invalidates tokens.

Registration accepts `{"name":"Test User","email":"user@example.com","password":"..."}`;
login accepts the email and password. Passwords must be at least 12 characters
and no more than 72 UTF-8 bytes; names are required and limited to 150 characters.
Registration does not verify email addresses. Never put real passwords or keys
in documentation or version control.

## Request authorization

See [security flow diagrams](SECURITY-FLOW.md) for a visual walkthrough.

The rate-limit filter checks configured paths using its per-client bucket. A
rejected request receives 429 and is sent to `ErrorLogService`. Depending on
filter order, this may happen before JWT authentication; user fields may then
be null, even when the request contains a token.

For a protected request, the Spring Security resource server authenticates the
bearer JWT. `SecurityFilterConfig` applies route rules: `/info` and `/info/**`
require the `ADMIN` authority. Missing or invalid authentication is handled by
`UnauthorizedEntryPoint`. Route-level denials are handled by Spring Security;
they do not pass through the service guard.

For `POST /info/create` and `GET /info`, the service-level sequence is:

```text
InfoController
  -> InfoService.createInfo / InfoService.getInfos
  -> ServiceAccessGuard.require(request, null, InfoService, W / R)
  -> UserExtractor.extract
  -> SuperPermissionExtractor.extract(super_permission)
  -> ExtractedUser.can -> Permission.anyImplies
  -> allow repository call, or throw ServiceAccessDeniedException
```

`UserExtractor` reads authenticated JWT claims; it also supports authentication
details and server-side request attributes named `claims` and `user` as
fallbacks for missing claims. Those attributes must only be supplied by trusted
server-side code. `SuperPermissionExtractor` recognizes service names and
permissions, ignoring unknown values. `WRDU` grants all four operations;
otherwise a permission must match the requested operation.

An example `users.super_permission` value is:

```json
{
  "service": {
    "InfoService": ["R", "W"]
  }
}
```

Permissions are copied into the JWT at login, so changing the database value
does not update existing tokens. Log in again to obtain an updated token.

**Current scope:** `createInfo` checks `W` and `getInfos` checks `R`. `getInfo`,
`getPageInfos`, and `getAllBot` do not currently invoke the service guard; their
HTTP routes still require `ADMIN`. `SecOpsAspect` requires a class-level
`@SecOps` annotation, which is currently commented out on `InfoService`;
method annotations alone do not enable that policy.

`GET /users` requires authentication and `UserControlService` permission `R`.
It returns a `data` array of users with `name`, `email`, `role`, and
`super_permission`. The permission value is a JSON string or `null` when unset;
password hashes are not included.

## Error handling and logging

```text
Controller/service exception
  -> GlobalExceptionHandler
  -> ErrorLogService
  -> ErrorLogMyBatis -> error_log
  -> JSON error response
```

`ServiceAccessDeniedException` becomes a 403 explaining whether the service is
missing or its required operation is not granted; the database message includes
the reason, service, operation, user ID, and role. A service with an empty
permission list is treated as present but without any operation permission.
`UnauthorizedEntryPoint` and `RateLimitFilter` also call `ErrorLogService`
directly. `ErrorLogService` obtains the user ID from authenticated JWT claims
and looks up the current name in `users`. It puts those values in the response
and stores a snapshot in `error_log`. Unknown users and failures before
authentication have null user fields. Database logging failures are logged and
do not intentionally replace the original response.

Spring Security route-level 403 responses do not use `GlobalExceptionHandler`
or this service-denial logging path. The rate-limit filter is outside MVC, so
`@RestControllerAdvice` does not handle errors originating inside that filter.

## Rebuilding after package moves

Stop any running application and perform a clean rebuild before restarting it,
so old compiled classes are not scanned alongside the new packages:

```sh
./mvnw clean test
```

Set `DB_USERNAME` and `DB_PASSWORD` in the application and test environment to
the database credentials; neither has a default. Use a dedicated database
account with only the permissions the application needs, and keep its password
in a secret manager rather than in source control. The integration tests use
the configured MySQL database. Rotate any credentials previously committed or
shared; removing them from configuration does not remove them from Git history.
Existing `users.name` and `error_log.name` fields may be null; populate users'
names to include them in new error logs. With Hibernate schema updates disabled,
ensure both tables have nullable `name VARCHAR(150)` columns and `error_log`
has a nullable `user_id BIGINT` column before deployment.
