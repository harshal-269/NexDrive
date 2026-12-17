# NexDrive

NexDrive is a cloud-based file management application built with a **Spring Boot microservices backend** and a **React frontend**. It provides authenticated users with a workspace to upload, organize, preview, download, and manage files.

**Live application:** https://nexdrive-20.vercel.app/drive  
**Repository:** https://github.com/harshal-269/NexDrive

---

## Overview

The backend separates identity management, file metadata and operations, and object storage into independently deployable services.

| Area | Implementation |
|---|---|
| Application architecture | Spring Boot microservices |
| Backend language | Java 21 |
| Backend framework | Spring Boot 4.1.1 |
| Frontend | React 19, React Router 7 |
| Frontend build tool | Vite 6 |
| Relational database | TiDB Cloud (MySQL-compatible) |
| Object storage | Cloudflare R2 (S3-compatible API) |
| Authentication | Spring Security, JWT with RSA, Google OAuth 2.0 |
| Inter-service communication | HTTP APIs; internal service authentication |
| Containerization | Docker |
| Frontend hosting | Vercel |
| Backend hosting | Render |

## Application capabilities

### File and folder management
- Upload, download, and delete files.
- Create and browse folders.
- Search, filter, and sort files.
- Switch between grid and list views.
- Preview supported PDF, image, and text files.
- View upload progress and storage usage.
- Configured 10 MB per-file upload limit and 500 MiB per-user storage quota.

### Identity and security
- User registration and login.
- JWT-based authentication using RSA keys.
- Access-token and refresh-token lifecycle, including refresh-token rotation.
- Google OAuth 2.0 sign-in.
- BCrypt password hashing.
- Protected frontend routes and user-associated file ownership checks.
- Internal authentication for Drive-Service to Storage-Service requests.

## Architecture

```mermaid
flowchart TD
    U[User / Browser] --> FE[React Frontend<br/>Vercel]
    FE --> AUTH[Auth-Service<br/>Spring Boot]
    FE --> DRIVE[Drive-Service<br/>Spring Boot]
    DRIVE --> STORAGE[Storage-Service<br/>Spring Boot]
    AUTH --> AUTHDB[(TiDB Cloud<br/>Auth Database)]
    DRIVE --> DRIVEDB[(TiDB Cloud<br/>Drive Database)]
    STORAGE --> R2[(Cloudflare R2<br/>Object Storage)]
```

### Backend services

| Service | Local port | Responsibility |
|---|---:|---|
| Auth-Service | 8093 | Registration, login, JWT issuance, refresh tokens, and Google OAuth |
| Drive-Service | 8091 | File and folder APIs, metadata, ownership, and storage-usage operations |
| Storage-Service | 8092 | Object upload, retrieval, and deletion through Cloudflare R2 |
| Service Registry | 8761 | Eureka service discovery for local development |
| Admin Server | 1111 | Local service monitoring |

In the deployed environment, the frontend communicates with Auth-Service and Drive-Service. Drive-Service calls Storage-Service using its configured service URL and internal authentication. The Service Registry and Admin Server are included for the local development architecture and are not part of the deployed three-service request path.

## Technology details

The following stack is based on the project configuration and dependency manifests.

| Layer | Technologies |
|---|---|
| Language and runtime | Java 21 |
| Application framework | Spring Boot 4.1.1, Spring Framework |
| Web and API | Spring Web MVC |
| Persistence | Spring Data JPA, Hibernate, MySQL Connector/J |
| Security | Spring Security, OAuth 2.0 Client, OAuth 2.0 Resource Server, JWT/RSA |
| Service communication | Spring Cloud OpenFeign, Spring Cloud LoadBalancer |
| Service discovery | Netflix Eureka Client |
| Health and monitoring | Spring Boot Actuator |
| Frontend | React 19, React DOM 19, React Router 7 |
| Frontend tooling | Vite 6, JavaScript, HTML, CSS |
| Object storage integration | AWS SDK for Java 2.x S3 client |
| Managed infrastructure | TiDB Cloud, Cloudflare R2 |
| Build | Maven, npm |
| Deployment | Docker, Render, Vercel |

## Deployment

The frontend and three backend services are deployed independently.

| Component | Hosting provider | Deployment URL |
|---|---|---|
| Web application | Vercel | [nexdrive-20.vercel.app/drive](https://nexdrive-20.vercel.app/drive) |
| Auth-Service | Render | [nexdrive-auth-service.onrender.com](https://nexdrive-auth-service.onrender.com) |
| Drive-Service | Render | [drive-service-919u.onrender.com](https://drive-service-919u.onrender.com) |
| Storage-Service | Render | [nexdrive-storage-service-xjcn.onrender.com](https://nexdrive-storage-service-xjcn.onrender.com) |

### Health checks

| Service | Health endpoint |
|---|---|
| Auth-Service | [Actuator health](https://nexdrive-auth-service.onrender.com/actuator/health) |
| Drive-Service | [Actuator health](https://drive-service-919u.onrender.com/actuator/health) |
| Storage-Service | [Actuator health](https://nexdrive-storage-service-xjcn.onrender.com/actuator/health) |

**Hosting consideration:** The backend services currently use Render's Free plan. Free web services may spin down after inactivity, which can cause a delay on the first request after idle time. Uptime monitoring is configured, but it does not guarantee uninterrupted availability.

## Repository structure

```text
NexDrive/
├── Admin-Server/
├── Auth-Service/
│   └── Dockerfile
├── Drive-Service/
│   └── Dockerfile
├── Service-Registry/
├── Storage-Service/
│   └── Dockerfile
└── drive-frontend/
```

## Run locally

### Prerequisites

- Java 21
- Node.js and npm
- Git
- A configured relational database and, when testing uploads, an S3-compatible object-storage account
- IntelliJ IDEA or another Java IDE (optional)

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure the services

Configure each service using its application configuration and environment variables. Values differ by service and environment. Typical configuration includes:

| Configuration | Purpose |
|---|---|
| Database JDBC URL and credentials | Relational database connection |
| Google OAuth client ID and secret | Google sign-in |
| RSA key file paths | JWT signing and verification |
| Storage-Service base URL | Drive-to-Storage communication |
| Internal service token | Authenticated internal requests |
| R2 endpoint, bucket, region, and credentials | Object storage access |
| Frontend origin | CORS and OAuth redirect handling |

Use local development values in your IDE run configurations or environment. Do not commit credentials, private keys, access tokens, or production environment files.

### 3. Start the backend

Run each application service in a separate terminal. Start the Service Registry first if using Eureka-based local discovery.

**Windows:**

```cmd
cd Auth-Service
mvnw.cmd spring-boot:run
```

Repeat for `Drive-Service` and `Storage-Service`. Start `Service-Registry` and `Admin-Server` when using the corresponding local infrastructure components.

**macOS / Linux:**

```bash
cd Auth-Service
./mvnw spring-boot:run
```

### 4. Start the frontend

```bash
cd drive-frontend
npm install
npm run dev
```

Open the local URL printed by Vite in the terminal (commonly http://localhost:5173).

## Docker

The three application services include individual Dockerfiles:

- `Auth-Service/Dockerfile`
- `Drive-Service/Dockerfile`
- `Storage-Service/Dockerfile`

Build and run each service with its required environment configuration, key files, database connection, and dependent service URLs. Keep secrets outside the image and inject them at runtime.

## Verification checklist

For local changes and deployment checks, verify the complete application flow:

- Registration, login, Google OAuth, and token refresh.
- Folder creation and folder browsing.
- File upload, download, preview, and deletion.
- Drive-Service to Storage-Service authentication and communication.
- User ownership and cross-user access isolation.
- File-size and storage-quota enforcement.
- Object creation and deletion in Cloudflare R2.

A successful health endpoint confirms service health at that endpoint; it does not independently verify every end-to-end workflow.

## Roadmap

- [x] Separate authentication, drive, and storage services
- [x] JWT authentication with RSA
- [x] Refresh-token lifecycle
- [x] Google OAuth 2.0 integration
- [x] File and folder management
- [x] Search, filtering, sorting, and grid/list views
- [x] Supported file previews
- [x] TiDB Cloud database integration
- [x] Cloudflare R2 object storage integration
- [x] Dockerfiles for application services
- [x] Frontend and backend deployment
- [ ] Recent Files view
- [ ] Recycle Bin and restore workflow
- [ ] Rename and move operations
- [ ] Expanded integration and security testing
- [ ] Production backup and recovery procedures

## Developer

**Harshal Darandale**  
[GitHub](https://github.com/harshal-269) · [Portfolio](https://harshal20-portfolio.vercel.app/) · [LeetCode](https://leetcode.com/u/harshal-269/)
