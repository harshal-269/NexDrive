# NexDrive

**A cloud-based file management platform built with Spring Boot microservices and React.**

NexDrive gives users a secure workspace to upload, organize, preview, download, and manage files through a modern web application.

[Live Application](https://nexdrive-20.vercel.app/drive) · [Source Code](https://github.com/harshal-269/NexDrive)

---

## Overview

NexDrive uses a microservices architecture to separate authentication, file management, and object storage. Each service has a focused responsibility and can be developed and deployed independently.

## Features

- **Authentication:** Registration, login, JWT authentication with RSA keys, refresh-token rotation, and Google OAuth 2.0.
- **File management:** Upload, download, and delete files.
- **Folder management:** Create and browse folders.
- **File discovery:** Search, filter, and sort files; switch between grid and list views.
- **File preview:** Preview supported PDF, image, and text files.
- **Storage tracking:** View upload progress and storage usage.
- **Access control:** Protected routes, user-associated file ownership, and authenticated internal service requests.
- **Cloud storage:** Store file objects in Cloudflare R2.

The current application configuration includes a **10 MB per-file upload limit** and a **500 MiB per-user storage quota**.

## Architecture

```mermaid
flowchart TD
    U[User / Browser] --> FE[React Frontend]
    FE --> AUTH[Auth-Service]
    FE --> DRIVE[Drive-Service]
    DRIVE --> STORAGE[Storage-Service]
    AUTH --> AUTHDB[(TiDB Cloud)]
    DRIVE --> DRIVEDB[(TiDB Cloud)]
    STORAGE --> R2[(Cloudflare R2)]
```

### Services

| Service | Responsibility | Local Port |
|---|---|---:|
| **Auth-Service** | Registration, login, JWT issuance, refresh tokens, and Google OAuth | 8093 |
| **Drive-Service** | File and folder APIs, metadata, ownership, and storage usage | 8091 |
| **Storage-Service** | Object upload, retrieval, and deletion through Cloudflare R2 | 8092 |
| **Service-Registry** | Eureka service discovery for local development | 8761 |
| **Admin-Server** | Local service monitoring | 1111 |

The frontend communicates with Auth-Service and Drive-Service. Drive-Service communicates with Storage-Service using its configured service URL and internal authentication. Service-Registry and Admin-Server support the local development setup.

## Technology Stack

| Area | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1.1, Spring Web MVC |
| **Security** | Spring Security, JWT/RSA, OAuth 2.0 |
| **Persistence** | Spring Data JPA, Hibernate |
| **Service communication** | Spring Cloud OpenFeign, Spring Cloud LoadBalancer |
| **Service discovery** | Netflix Eureka |
| **Frontend** | React 19, React Router 7, JavaScript |
| **Build tools** | Maven, Vite 6, npm |
| **Database** | TiDB Cloud (MySQL-compatible) |
| **Object storage** | Cloudflare R2, AWS SDK for Java 2.x |
| **Deployment** | Docker, Render, Vercel |

## Deployment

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

> **Hosting note:** The backend services use Render's Free plan. They may spin down after inactivity, which can cause a delay on the first request.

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

## Run Locally

### Prerequisites

- Java 21
- Node.js and npm
- Git
- Configured database, Google OAuth credentials, RSA key files, and Cloudflare R2 credentials for the features you want to run

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure the services

Configure each service using its application configuration and environment variables. Depending on the service and environment, this includes:

- Database connection details
- Google OAuth client ID and secret
- RSA key paths for JWT signing and verification
- Storage-Service URL and internal service authentication
- Cloudflare R2 endpoint, bucket, region, and credentials
- Frontend origin for CORS and OAuth redirects

Use `Auth-Service/.env.example` and `drive-frontend/.env.example` as configuration references. Supply real values through your local environment or IDE run configurations. **Never commit credentials, private keys, access tokens, or production environment files.**

### 3. Start the backend

Run each service in a separate terminal. Start Service-Registry first when using Eureka-based local discovery.

**Windows (from the repository root):**

```cmd
cd Auth-Service
mvnw.cmd spring-boot:run
```

**macOS / Linux (from the repository root):**

```bash
cd Auth-Service
./mvnw spring-boot:run
```

Repeat the relevant command for Drive-Service and Storage-Service. Start Admin-Server when local monitoring is required.

### 4. Start the frontend

Open another terminal from the repository root:

```bash
cd drive-frontend
npm install
npm run dev
```

Open the local development URL printed by Vite.

## Docker

Dockerfiles are provided for the three application services:

- `Auth-Service/Dockerfile`
- `Drive-Service/Dockerfile`
- `Storage-Service/Dockerfile`

Build and run each service with its required environment configuration, key files, database connection, and dependent service URLs. Inject secrets at runtime rather than storing them in Docker images.

## Developer

**Harshal Darandale**

[GitHub](https://github.com/harshal-269) · [Portfolio](https://harshal20-portfolio.vercel.app/) · [LeetCode](https://leetcode.com/u/harshal-269/)
