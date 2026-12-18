# NexDrive Configuration Reference

This page documents configuration keys found in the checked-in application properties and example environment files. Configure real values in local environment variables or hosting-provider secret settings. Never commit credentials, private keys or real tokens.

## 1. Frontend

File: `drive-frontend/.env.example`

| Variable | Purpose | Local default |
|---|---|---|
| `VITE_API_BASE_URL` | Drive-Service base URL | `http://localhost:8091` |
| `VITE_AUTH_API_BASE_URL` | Auth-Service base URL | `http://localhost:8093` |

Vite variables prefixed with `VITE_` are exposed to browser code. Never put secrets in them.

## 2. Auth-Service

| Variable | Purpose |
|---|---|
| `PORT` | HTTP port; default 8093 |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER` | Auth database connection; local default is H2 |
| `EUREKA_CLIENT_ENABLED` | Enable/disable Eureka client |
| `EUREKA_USERNAME`, `EUREKA_PASSWORD` | Eureka credentials |
| `EUREKA_REGISTER_WITH_EUREKA`, `EUREKA_FETCH_REGISTRY` | Eureka registration and registry-fetch flags |
| `NEXDRIVE_PUBLIC_KEY_PATH`, `NEXDRIVE_PRIVATE_KEY_PATH` | RSA key file paths used to issue JWTs |
| `NEXDRIVE_OTP_PEPPER` | Secret pepper used for OTP hashing |
| `GMAIL_CLIENT_ID`, `GMAIL_CLIENT_SECRET`, `GMAIL_REFRESH_TOKEN`, `GMAIL_FROM` | Gmail API email-delivery configuration |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth login client |
| `NEXDRIVE_FRONTEND_URL` | Frontend redirect/CORS origin |
| `NEXDRIVE_MONITOR_USERNAME`, `NEXDRIVE_MONITOR_PASSWORD` | Protected Actuator monitoring credentials |

The repository's `Auth-Service/.env.example` provides placeholder examples for several of these values.

## 3. Drive-Service

| Variable | Purpose |
|---|---|
| `PORT` | HTTP port; default 8091 |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER` | Drive database connection; local default is H2 |
| `DB_MIGRATIONS_ENABLED` | Enables Flyway migrations; default false |
| `EUREKA_CLIENT_ENABLED`, `EUREKA_USERNAME`, `EUREKA_PASSWORD` | Eureka client configuration |
| `EUREKA_REGISTER_WITH_EUREKA`, `EUREKA_FETCH_REGISTRY` | Eureka registration and registry-fetch flags |
| `DRIVE_STORAGE_URL` | Storage-Service URL; local default `http://localhost:8092` |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | Shared secret for Drive-Service → Storage-Service requests |
| `NEXDRIVE_PUBLIC_KEY_PATH` | RSA public-key path used to validate access tokens |
| `NEXDRIVE_MONITOR_USERNAME`, `NEXDRIVE_MONITOR_PASSWORD` | Protected Actuator monitoring credentials |
| `NEXDRIVE_FRONTEND_URL` | Allowed frontend origin |

Additional settings currently in properties:
- Upload file limit: 10 MB.
- Multipart request limit: 12 MB.
- Default per-user quota: 524,288,000 bytes (500 MiB).

## 4. Storage-Service

| Variable | Purpose |
|---|---|
| `PORT` | HTTP port; default 8092 |
| `EUREKA_CLIENT_ENABLED`, `EUREKA_USERNAME`, `EUREKA_PASSWORD` | Eureka client configuration |
| `EUREKA_REGISTER_WITH_EUREKA`, `EUREKA_FETCH_REGISTRY` | Eureka registration and registry-fetch flags |
| `STORAGE_PROVIDER` | `filesystem` or `r2`; default `filesystem` |
| `DRIVE_STORAGE_DIR` | Filesystem object directory; default `./data/objects` |
| `CLOUDFLARE_R2_ENDPOINT` | R2 S3-compatible endpoint |
| `CLOUDFLARE_R2_REGION` | R2 region; default `auto` |
| `CLOUDFLARE_R2_BUCKET` | R2 bucket name |
| `CLOUDFLARE_R2_ACCESS_KEY`, `CLOUDFLARE_R2_SECRET_KEY` | R2 credentials |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | Token required by internal object endpoints |
| `NEXDRIVE_MONITOR_USERNAME`, `NEXDRIVE_MONITOR_PASSWORD` | Protected Actuator monitoring credentials |

Storage-Service multipart settings currently allow 10 MB files and 11 MB requests.

## 5. Service-Registry and Admin-Server

| Component | Variables |
|---|---|
| Service-Registry | `EUREKA_USERNAME`, `EUREKA_PASSWORD` |
| Admin-Server | `EUREKA_USERNAME`, `EUREKA_PASSWORD`, `NEXDRIVE_ADMIN_USERNAME`, `NEXDRIVE_ADMIN_PASSWORD` |

The checked-in configuration uses ports 8761 for Service-Registry and 1111 for Admin-Server.

## 6. RSA key setup

Auth-Service needs an RSA public/private key pair. Drive-Service needs the matching public key. Configure file paths using the variables above and provision the files securely to each service at runtime. Never commit private keys.

## 7. Production checklist

- Use production database credentials and TLS-enabled database URLs supplied by the database provider.
- Use strong, unique values for all secrets.
- Set the correct public frontend origin and service URLs.
- Confirm Eureka is enabled only when a reachable registry is deployed.
- If using R2, set `STORAGE_PROVIDER=r2` and provide all R2 values.
- If using filesystem storage, mount persistent storage at the configured directory.
- Keep management endpoints protected and avoid exposing secrets in logs.
- Do not share or paste secret values into issues, pull requests or chat.
