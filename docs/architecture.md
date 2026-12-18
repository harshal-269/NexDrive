# NexDrive Architecture

## 1. System overview

NexDrive is a browser-based file management application. Its frontend is a React application, while backend responsibilities are split across Spring Boot services.

The repository contains five backend applications:

| Component | Responsibility |
|---|---|
| Auth-Service | Registration, email verification, login, token lifecycle, password reset and Google OAuth |
| Drive-Service | Authenticated drive operations, file/folder metadata, recycle bin and per-user quota |
| Storage-Service | Private binary-object persistence through local filesystem or Cloudflare R2 |
| Service-Registry | Netflix Eureka registry for service registration and discovery |
| Admin-Server | Spring Boot Admin dashboard for discovered services |

The frontend is in `drive-frontend/`.

## 2. High-level architecture

```mermaid
flowchart LR
    B[Browser] --> FE[React / Vite]
    FE -->|Auth API| AUTH[Auth-Service]
    FE -->|Bearer JWT| DRIVE[Drive-Service]
    DRIVE -->|OpenFeign + internal token| STORAGE[Storage-Service]
    AUTH --> AUTHDB[(Auth database)]
    DRIVE --> DRIVEDB[(Drive database)]
    STORAGE --> FS[(Filesystem)] 
    STORAGE --> R2[(Cloudflare R2)]
    REG[Eureka Service-Registry] -. registration/discovery .-> AUTH
    REG -. registration/discovery .-> DRIVE
    REG -. registration/discovery .-> STORAGE
    ADMIN[Admin-Server] -. monitors .-> REG
```

The diagram represents the intended service responsibilities visible in the source. The database labels are logical: Auth-Service and Drive-Service each configure their own datasource. Production configuration identifies TiDB Cloud; local defaults use separate H2 file databases.

## 3. Request boundaries

- The browser calls Auth-Service for account and session operations.
- The browser calls Drive-Service for drive operations and supplies an access token in the `Authorization: Bearer` header.
- Drive-Service validates RS256 JWTs using the configured public key, issuer and audience.
- Drive-Service calls Storage-Service through the `StorageClient` OpenFeign client.
- Storage-Service protects its `/internal/objects/**` endpoints with the `X-Internal-Token` header.
- Storage-Service selects its persistence provider through `STORAGE_PROVIDER`.

## 4. Service responsibilities and code entry points

| Component | Useful entry points |
|---|---|
| Auth-Service | `controller/AuthController.java`, `service/AuthService.java`, `service/EmailRegistrationService.java`, `service/PasswordResetService.java` |
| Drive-Service | `controller/DriveController.java`, `service/DriveService.java`, `service/ItemService.java`, `service/FileValidationService.java` |
| Storage-Service | `controller/StorageController.java`, `service/StorageService.java`, `security/InternalAuthFilter.java`, `config/R2ClientConfig.java` |
| Service-Registry | `Service_Registry` application and Eureka configuration |
| Admin-Server | Spring Boot Admin application and security configuration |

## 5. Important design choices

### Metadata and file bytes are separate

Drive-Service owns file and folder metadata. Storage-Service owns the binary object. The DriveItem UUID is used as the object identifier passed to Storage-Service.

### Authentication and internal service authentication are separate

User-facing Drive API requests use JWT access tokens. Drive-Service-to-Storage-Service calls use a separate shared internal token. Do not expose that internal token to the browser.

### Storage provider is configurable

- `filesystem`: local directory configured by `DRIVE_STORAGE_DIR` (default `./data/objects`).
- `r2`: Cloudflare R2 using the S3-compatible client configuration.

## 6. Deployment notes

The README lists the current public frontend and Render service URLs. Actual service discovery, network reachability, persistent storage, environment variables and production health should be verified in the hosting dashboards; this document does not assume that every local component is publicly exposed.

## 7. Related documentation

- [Authentication flow](authentication-flow.md)
- [File upload and download flow](file-upload-flow.md)
- [API reference](api-reference.md)
- [Data model](data-model.md)
- [Configuration reference](configuration.md)
- [Local development](local-development.md)
