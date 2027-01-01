# NexDrive API Reference

This reference is based on the controllers and frontend API clients in the repository. It documents routes currently present in source; it is not a claim that every route is publicly reachable in a deployed environment.

## Conventions

- Auth-Service base URL is configured by `VITE_AUTH_API_BASE_URL` (local default: `http://localhost:8093`).
- Drive-Service base URL is configured by `VITE_API_BASE_URL` (local default: `http://localhost:8091`).
- Drive endpoints require a valid access token in `Authorization: Bearer <access-token>`.
- Auth request bodies are JSON unless otherwise stated.
- Drive upload uses `multipart/form-data` with a part named `file`.
- UUID path/query values are represented as `{id}` and `{parentId}`.

## Auth-Service

Base path: `/api/auth`

| Method | Endpoint | Purpose | Request |
|---|---|---|---|
| POST | `/register` | Start registration and send verification code | JSON: email, password |
| POST | `/register/verify` | Verify registration code and complete registration | JSON: email, otp |
| POST | `/register/resend` | Resend pending registration code | JSON: email |
| POST | `/password/forgot` | Request password-reset code | JSON: email |
| POST | `/password/reset` | Confirm reset and set new password | JSON: email, otp, newPassword |
| POST | `/login` | Authenticate with email/password | JSON: email, password |
| POST | `/refresh` | Rotate/refresh session tokens | JSON: refreshToken |
| POST | `/logout` | Revoke refresh-token session | JSON: refreshToken |
| POST | `/oauth/exchange` | Exchange one-time OAuth code for application tokens | JSON: code |

Google sign-in is initiated by the frontend at `/oauth2/authorization/google`; the OAuth callback is handled by Spring Security before the frontend exchanges the one-time code.

Registration and resend endpoints return HTTP 202 responses. Registration verification returns HTTP 201. The remaining success status codes are defined in `AuthController.java`.

## Drive-Service

Base path: `/api`

All endpoints below are authenticated.

| Method | Endpoint | Purpose | Inputs |
|---|---|---|---|
| POST | `/folders` | Create a folder | JSON: name, optional parentId |
| GET | `/items` | List items in a folder/root | Optional query: parentId |
| GET | `/items/{id}` | Read one owned item (used to resolve folder paths) | Path UUID |
| POST | `/files` | Upload a file | Multipart part: file; optional query: parentId |
| GET | `/files/download/{id}` | Download a file | Path UUID |
| DELETE | `/items/{id}` | Move an item to Recycle Bin | Path UUID |
| DELETE | `/items/{id}/permanent` | Permanently delete an active item | Path UUID |
| GET | `/bin` | List Recycle Bin items | None |
| POST | `/bin/{id}/restore` | Restore an item | Path UUID |
| DELETE | `/bin/{id}` | Permanently delete an item from Recycle Bin | Path UUID |
| DELETE | `/bin` | Empty Recycle Bin | None |
| GET | `/storage/usage` | Read authenticated user's storage usage | None |

Upload limits and allowed file extensions are enforced by the application. See [Configuration](configuration.md) and [File flow](file-upload-flow.md).

## Storage-Service internal API

Base path: `/internal/objects`

These are service-to-service endpoints, not browser APIs. Requests must include the `X-Internal-Token` header with the configured shared secret.

| Method | Endpoint | Purpose | Input |
|---|---|---|---|
| PUT | `/{id}` | Store/replace an object | Multipart part: file |
| GET | `/{id}` | Retrieve an object | Path UUID |
| DELETE | `/{id}` | Delete an object | Path UUID |

## Response and error behavior

- Drive download responds with an attachment content disposition and `application/octet-stream`.
- Drive delete, restore and empty-bin operations return HTTP 204 when successful.
- Auth-Service enables Spring MVC Problem Details support.
- Exact error bodies can vary by exception handler and framework response. Consult the current controller and exception-handler implementation when integrating a new client.

## Keeping this reference current

When a controller mapping, DTO, authentication rule or response contract changes, update this file in the same pull request. For an interactive API explorer, consider adding Springdoc/OpenAPI separately; no OpenAPI UI is asserted by this document.
