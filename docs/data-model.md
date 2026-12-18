# NexDrive Data Model

This document describes the JPA entities currently visible in the repository. It is a source-level model overview, not a generated database schema or a substitute for checking the live TiDB schema/migrations.

## 1. Database ownership

Auth-Service and Drive-Service each configure their own datasource. Their local defaults are separate H2 file databases; production configuration is intended for TiDB/MySQL-compatible connectivity.

Storage-Service stores file bytes through its configured storage provider rather than owning the Drive metadata model.

## 2. Auth-Service entities

### User

The Auth-Service `User` entity maps to `users`.

| Field | Meaning |
|---|---|
| `id` | UUID primary key |
| `email` | Required email; unique |
| `password_hash` | Required password hash |
| `created_at` | Creation timestamp |
| `google_subject` | Optional unique Google identity subject |

### RefreshToken

The `refresh_tokens` entity belongs to a user through a many-to-one relationship.

| Field | Meaning |
|---|---|
| `id` | UUID primary key |
| `user_id` | Owning user |
| `token_hash` | Unique stored token hash |
| `family_id` | Refresh-token family identifier |
| `created_at` | Creation timestamp |
| `expires_at` | Current token expiry |
| `session_expires_at` | Absolute session expiry |
| `revoked_at` | Nullable revocation timestamp |
| `replaced_by_token_hash` | Nullable replacement-token hash |

Other Auth-Service entities include `EmailVerificationCode`, `PasswordResetCode` and `OAuthAuthorizationCode`. Their exact fields and lifecycle rules should be read from their entity and service implementations before changing the schema.

## 3. Drive-Service entities

### DriveItem

The `drive_items` entity represents both files and folders.

| Field | Meaning |
|---|---|
| `id` | UUID item identifier; also used as the storage object identifier for file bytes |
| `name` | Item name |
| `owner_id` | Owning user UUID |
| `parent_id` | Nullable parent folder UUID |
| `kind` | `FILE` or `FOLDER` |
| `status` | `PENDING`, `READY`, `DELETING` or `TRASHED` |
| `size` | File size in bytes |
| `media_type` | Recorded media type |
| `create_at` | Creation timestamp |
| `deleted_at` | Nullable deletion timestamp |
| `version` | JPA optimistic-lock version |

The entity declares indexes for owner/parent lookup, owner/item lookup and status/deletion-time lookup.

### User and RefreshToken

Drive-Service also contains local `User` and `RefreshToken` entities. The User ID is supplied as a UUID, and the refresh-token entity stores token hashes, family and expiry/revocation metadata. These are separate Java entity mappings from the Auth-Service entities; do not assume cross-service foreign keys.

### StorageQuotaLock

Drive-Service includes a `StorageQuotaLock` entity used by the quota-locking implementation. Consult its source and `StorageQuotaLockInitializer` before modifying quota concurrency behavior.

## 4. Conceptual relationships

```mermaid
erDiagram
    AUTH_USER ||--o{ AUTH_REFRESH_TOKEN : owns
    DRIVE_USER ||--o{ DRIVE_REFRESH_TOKEN : owns
    DRIVE_USER ||--o{ DRIVE_ITEM : owns
    DRIVE_ITEM ||--o{ DRIVE_ITEM : contains
    DRIVE_ITEM ||--o| STORAGE_OBJECT : identifies
```

The diagram is conceptual. `STORAGE_OBJECT` is a binary object addressed by the DriveItem UUID, not a JPA entity or relational foreign-key table in Storage-Service.

## 5. Important implementation notes

- A folder has no binary object; a file's DriveItem UUID is passed to Storage-Service as the object key.
- Item ownership is enforced in Drive-Service operations; clients should never supply an owner ID as an authority.
- A file can move through lifecycle statuses. See `DriveItem.Status` and the item service before relying on transition details.
- Refresh tokens are stored as hashes, not as the raw client token, in the entities shown.
- The actual deployed schema may differ because database migrations and JPA schema settings both exist. Verify migrations and the target database before applying manual DDL.

## 6. Source files

- `Auth-Service/src/main/java/com/nexdrive/auth/model/`
- `Drive-Service/src/main/java/com/hdev/Drive_Service/model/`
- `Drive-Service/src/main/java/com/hdev/Drive_Service/config/StorageQuotaLockInitializer.java`
