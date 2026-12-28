# Security flow visualization

## From request to service permission

Protected requests must pass JWT authentication and the service-level
permission check; there is no ADMIN-only InfoService route gate:

```mermaid
flowchart TD
    Client["Client: request with bearer token"] --> Rate["RateLimitFilter<br/>checks configured paths"]
    Rate -->|Limit exceeded| TooMany["429 Too Many Requests"]
    Rate -->|Allowed| Security["Spring Security<br/>validates JWT"]
    Security -->|Missing or invalid token| Unauthorized["401 Unauthorized"]
    Security -->|Authenticated| Controller["InfoController"]
    Controller --> Service["InfoService"]
    Service --> Aspect["ServicePermissionAspect<br/>class service + method permission"]
    Aspect --> Guard["ServiceAccessGuard.require<br/>InfoService + W or R"]
    Guard --> User["UserExtractor.extract"]
    User --> Current["CurrentUserAccess<br/>reload authenticated user's DB policy"]
    Current --> Permissions["SuperPermissionExtractor.extract<br/>users.super_permission"]
    Permissions --> Extracted["ExtractedUser<br/>user ID, role, permissions"]
    Extracted --> Check["ExtractedUser.can<br/>Permission.anyImplies"]
    Check -->|Permission granted| Repository["InfoRepository<br/>read or save"]
    Repository --> Success["Response"]
    Check -->|Permission missing| Denied["ServiceAccessDeniedException"]
    Denied --> Handler["GlobalExceptionHandler"]
    Handler --> Log["ErrorLogService<br/>saves error_log"]
    Log --> Forbidden["403 with denial reason"]
```

The rate limiter may run before authentication, so a 429 can have `null` user
fields even when the request includes a token. Route-level denials are handled
by Spring Security, not by `ServiceAccessGuard` or the service error handler.

## Inside the service check

```mermaid
sequenceDiagram
    participant C as InfoController
    participant S as InfoService
    participant AOP as ServicePermissionAspect
    participant G as ServiceAccessGuard
    participant U as UserExtractor
    participant A as CurrentUserAccess
    participant P as SuperPermissionExtractor
    participant E as ExtractedUser / Permission
    participant R as InfoRepository
    participant H as GlobalExceptionHandler

    C->>S: createInfo or getInfos
    S->>AOP: @ServicePermissions + @RequirePermission
    AOP->>G: require(request, null, InfoService, W or R)
    G->>U: extract(request, null)
    U->>U: Read authentication claims and trusted fallbacks
    U-->>G: Authenticated identity
    G->>A: Load current user role, active status, permissions
    A->>P: extract(database super_permission)
    P-->>A: Permissions by service
    A-->>G: Current ExtractedUser
    G->>E: can(InfoService, required)
    E-->>G: Granted or denied
    alt Granted
        G-->>AOP: Return user
        AOP-->>S: Proceed (including cache lookup)
        S->>R: Save or read info
        R-->>S: Result
        S-->>C: Response data
    else Denied
        G-->>AOP: Throw ServiceAccessDeniedException
        AOP-->>H: Exception propagates; service/cache not invoked
        H-->>C: 403 response; log error
    end
```

| Method | Required service permission |
| --- | --- |
| `InfoService.createInfo` | `W` (write) |
| `InfoService.getInfos` | `R` (read) |
| `InfoService.getInfo`, `getPageInfos`, `getAllBot` | `R` (read) |
| `UserControlService.getAllUsers` (`GET /users`) | `UserControlService:R` |
| `UserControlService.getAllErrors` (`GET /users/errors`) | `ErrorLogService:R` |

`WRDU` grants all four permissions; otherwise the requested permission must be
present. All InfoService reads, including `getInfo`, `getPageInfos`, and
`getAllBot`, require R before database access.
The 403 message distinguishes a missing service entry from a present service
without the required permission; an empty permission list grants no operations.

## Class-level service declaration

```java
@Service
@ServicePermissions(ServicePermissionWRDU.InfoService)
public class InfoService {
    @RequirePermission(Permission.W)
    public ApiResponse<InfoRes.InfoMainRes> createInfo(
            InfoDto.InfoReq dto, HttpServletRequest request) {
        // Business logic, without a manual accessGuard.require call.
    }
}
```

`ServicePermissionAspect` combines the class service with the method
permission and invokes the live-DB guard. All InfoService reads declare
`@RequirePermission(Permission.R)`. UserControlService declares its own service
on the class, but its error-log read method overrides it with
`@ServicePermissions(ServicePermissionWRDU.ErrorLogService)`.

Authorization runs before caching, including on cache hits, so revoked
permissions cannot return previously cached data. Public methods missing a
permission declaration fail closed. Invoke these services through injected
Spring proxies; self-calls and manually constructed instances do not receive
annotation interception.

## Where permissions come from

```mermaid
flowchart LR
    DB["users.super_permission"] --> Login["AuthService.login"]
    Login --> JWT["JWT: perms bitmask claim"]
    JWT --> User["UserExtractor"]
    User --> Current["CurrentUserAccess<br/>reload users row each guarded request"]
    DB --> Current
    Current --> Extractor["SuperPermissionExtractor"]
    Extractor --> Guard["ServiceAccessGuard"]
```

## Permission bitmask values and flow

**R = 1; W = 2 (not 1).** Each operation has a separate bit:

| Permission | Operation | Value | Binary |
| --- | --- | --- | --- |
| `R` | Read | `1` | `0001` |
| `W` | Write | `2` | `0010` |
| `D` | Delete | `4` | `0100` |
| `U` | Update | `8` | `1000` |
| `WRDU` | All four operations | `15` | `1111` |

Combine permissions using bitwise OR (`|`): `R | W = 1 | 2 = 3`,
`R | U = 1 | 8 = 9`, and `R | W | D | U = 15`. A value of `0`
means the service is configured but no operations are granted. Values outside
the integer range `0` to `15` are ignored and grant no permissions.

The same map is stored in `users.super_permission` and issued as the JWT
`perms` claim. The guard uses the current database map, not the token's
login-time snapshot. For a write request with `{"InfoService": 3}`, the flow is:

```text
JWT authenticates user ID
  -> CurrentUserAccess loads users.super_permission.InfoService = 3
  -> SuperPermissionExtractor decodes 3 into {R, W}
  -> ServiceAccessGuard verifies that InfoService is present
  -> Permission.anyImplies checks (grantedMask & requiredMask) == requiredMask
  -> W requires 2: (3 & 2) == 2 -> allow
  -> D requires 4: (3 & 4) != 4 -> deny with HTTP 403
```

`15` decodes into `WRDU` and allows R, W, D, and U **only for that service**.
For example, `{"UserControlService": 15}` never grants access to InfoService.
The guard denies a missing service before checking its operations. Passing
the guard does not bypass other application policies such as `SecOps`.

For example:

```json
{
  "InfoService": 3,
  "UserControlService": 15
}
```

Permissions are copied into the token at login for JWT authority conversion.
Service checks reload current DB permissions without caching or merging role
defaults, so revocations apply on the next guarded request even with the same
token. JWT authorities alone must not replace service guards. `UserExtractor`
also accepts server-side request attributes only when no authenticated JWT
exists and trusted code explicitly sets `jwtClaimsVerified=true`.
The guard then resolves that identity to an existing active database account.

For diagnostics, enable
`logging.level.com.stream.stream.common.control.ServiceAccessGuard=DEBUG`.
A read denied to a write-only user produces a decision like:

```text
Service authorization userId=20 role=ASSISTANT service=InfoService requiredPermission=R effectiveMask=2 allowed=false
```

No raw JWT is logged. Mask `1` allows R and denies W; mask `2` allows W and
denies R; mask `15` allows all four operations within that service. Separate
`SecOps` policies can still deny otherwise-permitted operations.

See [Project structure and security flow](ARCHITECTURE.md) for the full
package layout, registration, and error-logging details.
