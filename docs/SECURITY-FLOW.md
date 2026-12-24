# Security flow visualization

## From request to service permission

For `POST /info/create` and `GET /info`, the request must pass both the
route-level `ADMIN` check and the service-level permission check:

```mermaid
flowchart TD
    Client["Client: request with bearer token"] --> Rate["RateLimitFilter<br/>checks configured paths"]
    Rate -->|Limit exceeded| TooMany["429 Too Many Requests"]
    Rate -->|Allowed| Security["Spring Security<br/>validates JWT and route authority"]
    Security -->|Missing or invalid token| Unauthorized["401 Unauthorized"]
    Security -->|Not ADMIN| RouteDenied["403 route-level denial"]
    Security -->|ADMIN| Controller["InfoController"]
    Controller --> Service["InfoService"]
    Service --> Guard["ServiceAccessGuard.require<br/>InfoService + W or R"]
    Guard --> User["UserExtractor.extract"]
    User --> Permissions["SuperPermissionExtractor.extract<br/>super_permission claim"]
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
    participant G as ServiceAccessGuard
    participant U as UserExtractor
    participant P as SuperPermissionExtractor
    participant E as ExtractedUser / Permission
    participant R as InfoRepository
    participant H as GlobalExceptionHandler

    C->>S: createInfo or getInfos
    S->>G: require(request, null, InfoService, W or R)
    G->>U: extract(request, null)
    U->>U: Read authentication claims and trusted fallbacks
    U->>P: extract(claims)
    P-->>U: Permissions by service
    U-->>G: ExtractedUser
    G->>E: can(InfoService, required)
    E-->>G: Granted or denied
    alt Granted
        G-->>S: Return user
        S->>R: Save or read info
        R-->>S: Result
        S-->>C: Response data
    else Denied
        G-->>S: Throw ServiceAccessDeniedException
        S-->>H: Exception propagates
        H-->>C: 403 response; log error
    end
```

| Method | Required service permission |
| --- | --- |
| `InfoService.createInfo` | `W` (write) |
| `InfoService.getInfos` | `R` (read) |

`WRDU` grants all four permissions; otherwise the requested permission must be
present. `getInfo`, `getPageInfos`, and `getAllBot` do not currently call the
service guard, although their HTTP routes require `ADMIN`.
The 403 message distinguishes a missing service entry from a present service
without the required permission; an empty permission list grants no operations.

## Where permissions come from

```mermaid
flowchart LR
    DB["users.super_permission"] --> Login["AuthService.login"]
    Login --> JWT["JWT: super_permission claim"]
    JWT --> User["UserExtractor"]
    User --> Extractor["SuperPermissionExtractor"]
    Extractor --> Guard["ServiceAccessGuard"]
```

For example:

```json
{
  "service": {
    "InfoService": ["R", "W"]
  }
}
```

Permissions are copied into the token at login. After changing them in the
database, the user must log in again to get an updated token. `UserExtractor`
also accepts authentication details and server-side request attributes as
fallbacks for missing claims; those values must come from trusted server code.

See [Project structure and security flow](ARCHITECTURE.md) for the full
package layout, registration, and error-logging details.
