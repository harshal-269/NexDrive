# NexDrive Local Development

## 1. Prerequisites

- Git
- Java 21
- Node.js and npm
- Network access to any external services you choose to use (Google OAuth, Gmail API, TiDB Cloud or Cloudflare R2)

## 2. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

## 3. Configure local services

Each backend service has its own Spring Boot application and configuration.

Local defaults in Auth-Service and Drive-Service use H2 file databases. Storage-Service defaults to filesystem storage under `./data/objects`. Configure the RSA keys, internal service token, monitoring credentials, and any email/OAuth settings required for the flows you want to test.

See [Configuration Reference](configuration.md) for the variables and [Authentication Flow](authentication-flow.md) for the auth dependencies.

## 4. Start backend applications

Open a separate terminal for each service. From each service directory run:

Windows Command Prompt:

```cmd
mvnw.cmd spring-boot:run
```

macOS/Linux:

```bash
./mvnw spring-boot:run
```

The default ports declared in the applications are:

| Service | Default port |
|---|---:|
| Service-Registry | 8761 |
| Admin-Server | 1111 |
| Drive-Service | 8091 |
| Storage-Service | 8092 |
| Auth-Service | 8093 |

Start dependencies before services that register with Eureka. If you are not running Eureka locally, configure the Eureka client flags appropriately for the services.

## 5. Start the frontend

In a separate terminal:

```bash
cd drive-frontend
npm install
npm run dev
```

The frontend reads the Drive-Service and Auth-Service URLs from `.env` using the names shown in `.env.example`. Vite prints the local frontend URL when it starts.

## 6. Run tests and build

Backend tests (run inside each backend service directory):

```bash
./mvnw -B -ntp test
```

On Windows use `mvnw.cmd -B -ntp test`.

Frontend production build:

```bash
cd drive-frontend
npm ci
npm run build
```

The repository includes a GitHub Actions workflow that runs backend Maven tests for the five backend applications and builds the frontend.

## 7. Troubleshooting

- **Frontend cannot reach an API:** check both Vite API base URLs and confirm the backend port/service is running.
- **JWT validation fails:** verify Auth-Service and Drive-Service use the matching RSA key pair, issuer and audience.
- **Storage calls return 401:** verify the same `NEXDRIVE_STORAGE_INTERNAL_TOKEN` is configured in Drive-Service and Storage-Service.
- **Uploads fail:** check the 10 MB per-file limit and request-size settings across both services.
- **R2 operations fail:** verify provider selection, endpoint, bucket, region and credentials without exposing them.
- **Eureka registration fails:** confirm registry reachability and credentials, or disable Eureka clients for a standalone local setup.
