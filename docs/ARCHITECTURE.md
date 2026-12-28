# Project structure and security flow

## Source layout

All packages are under `com.stream.stream`.

| Package | Responsibility |
| --- | --- |
| `auth` | Registration, login, user repository, and request DTOs. |
| `entity` | User and role/service permission entities. |
| `info` | Info endpoints, business logic, DTOs, entity, and repositories. |
| `error` | Error responses, exception handling, and error-log persistence. |
| `security.authentication` | JWT encoder, decoder, and password encoder configuration. |
| `common.control` | User and permission extraction, service declarations, authorization aspect, and access checks. |
| `security.config` | Stateless filter chain, method security, and bounded async audit executor. |
| `security.jwt` | JWT role and service permission authority converter. |
| `security.handler` | JSON authentication (401) and access-denied (403) handlers. |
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
   role, and canonical bitmask `perms`. Inactive accounts cannot log in.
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
bearer JWT. `SecurityConfig` permits public login/register and `/test/v1` routes,
and requires authentication elsewhere. Service permissions, rather than an
ADMIN-only route rule, govern InfoService access. `JwtClaimsConverter` retains
the raw JWT and exposes `ROLE_ADMIN` and authorities such as `InfoService:R`.
Full access also exposes `InfoService:WRDU` and each individual operation.
Missing/invalid authentication and filter-level access denials use the JSON
handlers in `security.handler`. Method-security denials use the MVC advice.

For `POST /info/create` and `GET /info`, the service-level sequence is:

```text
InfoController
  -> InfoService.createInfo / InfoService.getInfos
  -> ServicePermissionAspect reads class service and method operation
  -> ServiceAccessGuard.require(request, null, InfoService, W / R)
  -> UserExtractor.extract authenticated identity
  -> CurrentUserAccess.reload users.role / is_active / super_permission
  -> SuperPermissionExtractor.extract database permissions
  -> ExtractedUser.can -> Permission.anyImplies
  -> allow repository call, or throw ServiceAccessDeniedException
```

`UserExtractor` reads authenticated JWT claims without merging request
attributes into them. Only when no authenticated JWT exists may trusted code
set the server-side attribute `jwtClaimsVerified=true` and provide `claims` or
`user` maps; never derive that marker from client input. ADMIN/DOCTOR (including
ROLE_ prefixes) may select a DTO ID; all other roles ignore it. Legacy `id`
claims are supported, falling back to `sub`. New tokens use the user ID for both.
`SuperPermissionExtractor` reads `perms` first, falling back only when absent to
`super_permission.service` or `super_permission`. Unknown/malformed values
cannot grant access. Results and nested permission sets are immutable.
The guard does not authorize from JWT permission snapshots: `CurrentUserAccess`
queries the authenticated user's row through JDBC on every check, avoiding
managed-entity and second-level caches. Current database role, active status,
and permissions are authoritative. DTO IDs never select the account whose
permissions are loaded; ADMIN/DOCTOR target overrides use the current DB role.
Missing/inactive accounts, invalid IDs, and database failures deny access.

An example `users.super_permission` value is:

```json
{
  "InfoService": 3,
  "ErrorLogService": 1,
  "UserControlService": 15
}
```

Bitmasks are R=1, W=2, D=4, U=8; 15 means WRDU. Legacy collections and compact
strings such as `"rw"` remain readable. Entity writes normalize known service
permissions to bitmasks, and login normalizes legacy rows into JWT `perms`.
The role/service table has a unique role/service/permission tuple; it does not
implicitly grant privileges or override the user's explicit permission map.
JWT permissions remain a login-time snapshot used by `JwtClaimsConverter` to
produce authorities, but service guards always use live database permissions.
Per-user permissions are the complete effective policy: role defaults are
neither unioned nor used to fill missing services. A database change takes
effect on the next guarded request without re-login. Do not authorize sensitive
operations solely through JWT authorities or `hasRole`; always retain the
service authorization check. `ServicePermissionAspect` runs before cache
advice, so annotated methods are checked even when `@Cacheable` returns a hit.

### Service permission annotations

Declare the service once on the class and each operation on its method:

```java
@Service
@ServicePermissions(ServicePermissionWRDU.InfoService)
public class InfoService {
    @RequirePermission(Permission.W)
    public ApiResponse<InfoRes.InfoMainRes> createInfo(
            InfoDto.InfoReq dto, HttpServletRequest request) {
        // Business logic; the aspect invokes ServiceAccessGuard first.
    }

    @RequirePermission(Permission.R)
    public List<InfoRes.InfoMainRes> getInfos(HttpServletRequest request) {
        // Read logic.
    }
}
```

Both annotations live in `common.control`. The aspect uses an
`HttpServletRequest` method argument, or the current servlet request if no such
argument exists. It calls the existing live-DB guard before business logic,
method cache lookup, or cache eviction. Manual guard calls are no longer
needed in annotated methods.

Every public method in a `@ServicePermissions` class must declare
`@RequirePermission`; missing declarations fail closed with an explicit
configuration error. A method-level `@ServicePermissions` overrides the class
service, as on `UserControlService.getAllErrors` for ErrorLogService. W, D, and
U are declared separately; none implies R.

As with other Spring AOP annotations, calls must go through the injected Spring
proxy. Do not instantiate protected services directly, use final protected
methods/classes, or rely on self-invocation for permission checks. Keep
business helpers private and call protected operations across bean boundaries.
`SecOps` remains independent of these JWT permission declarations.

`createInfo` checks W; all InfoService read methods check R before persistence
access. `SecOps` remains a separate operation-policy layer and does not replace
JWT permission enforcement.

`GET /users` requires authentication and `UserControlService` permission `R`.
It returns a `data` array of users with `name`, `email`, `role`, and
`super_permission`. The permission value is a JSON string or `null` when unset;
password hashes are not included.
`GET /users/errors` requires `ErrorLogService:R`, not UserControlService access.
There is no separate ErrorLogController; `ErrorLogService` handles internal audit
writes, which do not require end-user write grants.

Enable guard diagnostics with
`logging.level.com.stream.stream.common.control.ServiceAccessGuard=DEBUG`.
Each check logs authenticated user ID, current role, service, required
permission, effective bitmask, and allow/deny result; raw tokens are never logged.
If a DB mask of `2` still appears to allow a read, inspect `effectiveMask` and
restart from a clean build to ensure the current guard is running. The bit test
is `(effectiveMask & requiredMask) == requiredMask`; `2` grants W only.
`SecOps` can further deny a permitted operation when a class policy is enabled;
InfoService currently leaves its class-level `SecOps` annotation commented out.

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
The security 401/403 handlers submit independent snapshots to
`ErrorLogService.recordAsync` on the bounded `securityAuditExecutor`. They
capture the verified user ID before leaving the request thread and never rely
on thread-local authentication in the worker. Queue saturation logs an error;
audit loss does not replace the original security response. MVC advice and
`RateLimitFilter` retain synchronous logging and response enrichment.
`ErrorLogService` obtains the user ID from authenticated JWT claims
and looks up the current name in `users`. It puts those values in the response
and stores a snapshot in `error_log`. Unknown users and failures before
authentication have null user fields. Database logging failures are logged and
do not intentionally replace the original response.

Spring Security filter-level 403 responses use `RestAccessDeniedHandler`, not
`GlobalExceptionHandler`. The rate-limit filter is outside MVC, so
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
Also migrate `users.is_active` to `BOOLEAN NOT NULL DEFAULT TRUE` (backfill
existing users as active) and create `role_service_permission` with the entity's
unique tuple. Use controlled schema migrations in production, not Hibernate
`ddl-auto=update`. Legacy JSON rows are normalized on their next entity write;
backfill them before removing legacy readers.
