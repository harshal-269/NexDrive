# NexDrive

**A cloud-based file management platform built with Spring Boot microservices and React.**

NexDrive provides a secure workspace to upload, organize, preview, download, and manage files through a modern web application.

[![Live Application](https://img.shields.io/badge/Live%20App-Open%20NexDrive-2563eb?style=for-the-badge)](https://nexdrive-20.vercel.app/drive)

[Live Application](https://nexdrive-20.vercel.app/drive) · [Source Code](https://github.com/harshal-269/NexDrive)

> **Live project:** NexDrive is already deployed. Use the live application link above to try the hosted version. The local setup below is for development and runs separate local services and databases; it does not deploy changes to the live application or automatically connect to its production data.

---

## Overview

NexDrive uses a microservices architecture to separate authentication, file management, and object storage. Services can be developed and deployed independently.

## Features

- **Authentication:** Registration, login, JWT authentication with RSA keys, refresh-token rotation, and Google OAuth 2.0.
- **File management:** Upload, download, and delete files.
- **Folder management:** Create and browse folders.
- **File discovery:** Search, filter, and sort files; switch between grid and list views.
- **File preview:** Preview supported PDF, image, and text files.
- **Storage tracking:** View upload progress and storage usage.
- **Access control:** Protected routes, user-associated file ownership, and authenticated internal service requests.
- **Cloud storage:** Cloudflare R2 in the deployed environment; local filesystem storage is available for local development.

The current application configuration includes a **10 MB per-file upload limit** and a **500 MiB per-user storage quota**.

## Architecture

```mermaid
flowchart TD
    U[User / Browser] --> FE[React Frontend]
    FE --> AUTH[Auth-Service]
    FE --> DRIVE[Drive-Service]
    DRIVE --> STORAGE[Storage-Service]
    AUTH --> AUTHDB[(TiDB Cloud in production / H2 locally)]
    DRIVE --> DRIVEDB[(TiDB Cloud in production / H2 locally)]
    STORAGE --> R2[(Cloudflare R2 in production / Local filesystem locally)]
```

### Services

| Service | Responsibility | Local Port |
|---|---|---:|
| **Auth-Service** | Registration, login, JWT issuance, refresh tokens, and Google OAuth | 8093 |
| **Drive-Service** | File and folder APIs, metadata, ownership, and storage usage | 8091 |
| **Storage-Service** | Object upload, retrieval, and deletion | 8092 |
| **Service-Registry** | Eureka service discovery (optional for the local profile) | 8761 |
| **Admin-Server** | Local service monitoring (optional) | 1111 |

## Technology Stack

| Area | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1.1, Spring Web MVC |
| **Security** | Spring Security, JWT/RSA, OAuth 2.0 |
| **Persistence** | Spring Data JPA, Hibernate |
| **Service communication** | Spring Cloud OpenFeign, Spring Cloud LoadBalancer |
| **Service discovery** | Netflix Eureka |
| **Frontend** | React 19, React Router 7, JavaScript |
| **Build tools** | Maven Wrapper, Vite 6, npm |
| **Database** | TiDB Cloud (production), H2 (local defaults) |
| **Object storage** | Cloudflare R2 (production), local filesystem (local default) |
| **Deployment** | Docker, Render, Vercel |

## Live Deployment

| Component | Platform | URL |
|---|---|---|
| Web application | Vercel | [Open NexDrive](https://nexdrive-20.vercel.app/drive) |
| Auth-Service | Render | [Service URL](https://nexdrive-auth-service.onrender.com) |
| Drive-Service | Render | [Service URL](https://drive-service-919u.onrender.com) |
| Storage-Service | Render | [Service URL](https://nexdrive-storage-service-xjcn.onrender.com) |

### Health checks

- [Auth-Service](https://nexdrive-auth-service.onrender.com/actuator/health)
- [Drive-Service](https://drive-service-919u.onrender.com/actuator/health)
- [Storage-Service](https://nexdrive-storage-service-xjcn.onrender.com/actuator/health)

> **Hosting note:** The backend services use Render's Free plan and may spin down after inactivity. The first request after an idle period can take longer while a service starts.

---

## Run NexDrive Locally

These instructions are for a local development setup using the repository's local defaults: H2 databases and local filesystem object storage. You do not need production TiDB or Cloudflare R2 credentials for this mode.

### 1. Prerequisites

Install the following:

- **Git**
- **Java JDK 21** (make sure `java -version` works)
- **Node.js and npm** (make sure `node -v` and `npm -v` work)
- **OpenSSL** to generate the RSA key pair used by JWT
- **IntelliJ IDEA** (recommended for configuring backend environment variables)

Maven does not need to be installed separately; each backend service includes its own Maven Wrapper.

### 2. Clone the repository

Open a terminal and run:

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 3. Generate the local JWT RSA keys

From the repository root, create a `secrets` directory and generate a private/public key pair:

**Windows PowerShell:**

```powershell
New-Item -ItemType Directory -Force secrets
openssl genpkey -algorithm RSA -out secrets/auth-private.pem -pkeyopt rsa_keygen_bits:2048
openssl pkey -in secrets/auth-private.pem -pubout -out secrets/auth-public.pem
```

**macOS / Linux:**

```bash
mkdir -p secrets
openssl genpkey -algorithm RSA -out secrets/auth-private.pem -pkeyopt rsa_keygen_bits:2048
openssl pkey -in secrets/auth-private.pem -pubout -out secrets/auth-public.pem
```

Keep the private key secret. Do not commit the `secrets/` directory or real credentials.

### 4. Configure backend environment variables

The backend reads environment variables from the process/IDE run configuration. The `.env.example` file is a reference; Spring Boot does **not** automatically load it just because it exists.

For a simple local run, configure the following values in the run configuration for the indicated service.

**Auth-Service** (required for startup):

| Variable | Local value / purpose |
|---|---|
| `GOOGLE_CLIENT_ID` | OAuth 2.0 client ID from Google Cloud |
| `GOOGLE_CLIENT_SECRET` | Matching OAuth 2.0 client secret |
| `NEXDRIVE_MONITOR_USERNAME` | Local username for the protected health/monitoring endpoints |
| `NEXDRIVE_MONITOR_PASSWORD` | Local password for the protected health/monitoring endpoints |
| `EUREKA_CLIENT_ENABLED` | `false` to run without the optional local registry |
| `NEXDRIVE_PUBLIC_KEY_PATH` | `../secrets/auth-public.pem` (default) |
| `NEXDRIVE_PRIVATE_KEY_PATH` | `../secrets/auth-private.pem` (default) |
| `NEXDRIVE_OTP_PEPPER` | Long random secret; configure for OTP hashing |

For Google login locally, add this authorized redirect URI in your Google OAuth client:

`http://localhost:8093/login/oauth2/code/google`

**Drive-Service:** activate the `local` Spring profile. Its local profile uses H2, disables Eureka by default, and defaults the internal storage token to `local-dev-token`.

| Variable | Local value / purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `local` |
| `NEXDRIVE_PUBLIC_KEY_PATH` | `../secrets/auth-public.pem` (default) |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | `local-dev-token` (must match Storage-Service) |

**Storage-Service** (required for startup):

| Variable | Local value / purpose |
|---|---|
| `EUREKA_CLIENT_ENABLED` | `false` to run without the optional local registry |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | `local-dev-token` (must match Drive-Service) |
| `NEXDRIVE_MONITOR_USERNAME` | Local monitoring username |
| `NEXDRIVE_MONITOR_PASSWORD` | Local monitoring password |
| `STORAGE_PROVIDER` | `filesystem` (local default) |

**Frontend:** copy `drive-frontend/.env.example` to `drive-frontend/.env`. The example contains the local API URLs:

```env
VITE_API_BASE_URL=http://localhost:8091
VITE_AUTH_API_BASE_URL=http://localhost:8093
```

You can also create the file from the repository root:

```powershell
Copy-Item drive-frontend/.env.example drive-frontend/.env
```

> **Important:** The local Auth-Service configuration requires Google OAuth client credentials and monitoring credentials. Create a Google OAuth 2.0 client in Google Cloud and provide its client ID and secret. Do not paste real credentials into this README or commit them to Git.

### 5. Start the backend services

Start each backend service in a **separate terminal**. The commands below use the Maven Wrapper included in each service, so run them from that service's directory.

The local setup below does not require Service-Registry or Admin-Server. Eureka is disabled for Auth-Service and Storage-Service, and Drive-Service's `local` profile disables it by default.

**Terminal 1 — Storage-Service**

Set the required environment variables in this PowerShell window, then start the service:

```powershell
cd NexDrive\Storage-Service
$env:EUREKA_CLIENT_ENABLED="false"
$env:NEXDRIVE_STORAGE_INTERNAL_TOKEN="local-dev-token"
$env:NEXDRIVE_MONITOR_USERNAME="local-admin"
$env:NEXDRIVE_MONITOR_PASSWORD="change-this-local-password"
$env:STORAGE_PROVIDER="filesystem"
.\mvnw.cmd spring-boot:run
```

**Terminal 2 — Auth-Service**

```powershell
cd NexDrive\Auth-Service
$env:EUREKA_CLIENT_ENABLED="false"
$env:GOOGLE_CLIENT_ID="your-google-client-id"
$env:GOOGLE_CLIENT_SECRET="your-google-client-secret"
$env:NEXDRIVE_MONITOR_USERNAME="local-admin"
$env:NEXDRIVE_MONITOR_PASSWORD="change-this-local-password"
$env:NEXDRIVE_OTP_PEPPER="replace-with-a-long-random-secret"
.\mvnw.cmd spring-boot:run
```

**Terminal 3 — Drive-Service**

```powershell
cd NexDrive\Drive-Service
$env:SPRING_PROFILES_ACTIVE="local"
$env:NEXDRIVE_STORAGE_INTERNAL_TOKEN="local-dev-token"
.\mvnw.cmd spring-boot:run
```

Wait until each service has started successfully before opening the frontend. The first Maven run can take time because Maven downloads dependencies.

**macOS / Linux:** use the same environment variables with `export NAME=value` and run `./mvnw spring-boot:run` from each service directory. For example:

```bash
cd NexDrive/Storage-Service
export EUREKA_CLIENT_ENABLED=false
export NEXDRIVE_STORAGE_INTERNAL_TOKEN=local-dev-token
export NEXDRIVE_MONITOR_USERNAME=local-admin
export NEXDRIVE_MONITOR_PASSWORD=change-this-local-password
export STORAGE_PROVIDER=filesystem
./mvnw spring-boot:run
```

Repeat the equivalent setup for Auth-Service and Drive-Service using the variables listed above.

### 6. Start the frontend

Open another terminal:

```powershell
cd NexDrive\drive-frontend
npm install
npm run dev
```

Vite normally serves the app at [http://localhost:5173](http://localhost:5173). Open the URL printed in the terminal.

### 7. Local service URLs

| Component | Local URL |
|---|---|
| Frontend | [http://localhost:5173](http://localhost:5173) |
| Drive-Service | [http://localhost:8091](http://localhost:8091) |
| Auth-Service | [http://localhost:8093](http://localhost:8093) |
| Storage-Service | [http://localhost:8092](http://localhost:8092) |

The local health endpoints are `/actuator/health` on each backend service. If an endpoint is protected by monitoring security, use the monitoring credentials configured for that service.

### 8. Optional: run the service registry and admin server

The basic local setup above disables Eureka and does not need these services. If you want to explore service discovery and monitoring, configure the registry credentials and the matching Eureka client settings, then start Service-Registry before enabling Eureka clients. Admin-Server also requires its configured admin credentials and a running registry.

---

## Docker

Dockerfiles are provided for the three application services:

- `Auth-Service/Dockerfile`
- `Drive-Service/Dockerfile`
- `Storage-Service/Dockerfile`

Build and run each service with its required environment configuration, key files, database connection, and dependent service URLs. Inject secrets at runtime rather than storing them in Docker images.

## Project Structure

```text
NexDrive/
├── Admin-Server/
├── Auth-Service/
├── Drive-Service/
├── Service-Registry/
├── Storage-Service/
└── drive-frontend/
```

## Developer

**Harshal Darandale**

[GitHub](https://github.com/harshal-269) · [Portfolio](https://harshal20-portfolio.vercel.app/) · [LeetCode](https://leetcode.com/u/harshal-269/)
