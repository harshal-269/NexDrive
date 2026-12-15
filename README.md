# NexDrive 🚀
### Your files. Your space. Your control.

NexDrive is a cloud-drive-style file management application built with **Java 21, Spring Boot microservices, and React 19**. It provides authenticated users with a web workspace to upload, organize, preview, download, and manage files.

> **Project status:** Actively under development. Core file-management and authentication capabilities are implemented. The project is undergoing security, integration, and deployment preparation. Dockerfiles have been added for the three application services. **The application is not yet deployed as a live production service.**

---

## ✨ Features

### File workspace
- User registration and login.
- Upload and download files.
- Create and browse folders.
- Delete files and folders.
- Grid and list views.
- Search and filter files.
- Sort by name, date added, and file size.
- In-app previews for supported PDF, image, and text-based files.
- Upload progress feedback.
- Storage-usage display.
- Configured upload limit of **10 MB per file** and storage quota of **500 MiB per user**.

### Authentication and security
- BCrypt password hashing.
- JWT authentication using RSA keys.
- Access-token and refresh-token lifecycle.
- Refresh-token rotation and logout.
- Google OAuth 2.0 integration.
- Protected frontend routes.
- User-associated file metadata and ownership checks in Drive-Service.
- Internal authentication between Drive-Service and Storage-Service.

### Infrastructure and deployment preparation
- Three independently deployable Spring Boot application services.
- Dockerfiles for Auth-Service, Drive-Service, and Storage-Service.
- MySQL-compatible TiDB Cloud database configuration.
- Cloudflare R2 object-storage integration.
- Environment-based configuration for deployment.
- Local filesystem storage option for development.

---

## 🏗️ Architecture

NexDrive uses a React frontend backed by independently running Spring Boot services.

### Application architecture

```text
                         React Frontend
                           (5173)
                              |
                 +------------+------------+
                 |                         |
                 v                         v
            Auth-Service              Drive-Service
              (8093)                    (8091)
                                          |
                                          v
                                    Storage-Service
                                        (8092)
                                          |
                                          v
                              Object Storage Provider
                              (Local filesystem / R2)

             Service Registry (8761)     Admin Server (1111)
                  Eureka                    Monitoring
```

### Backend services

| Service | Local Port | Responsibility |
|---|---:|---|
| Auth-Service | 8093 | Registration, login, JWT, refresh tokens, and Google OAuth |
| Drive-Service | 8091 | File/folder APIs, metadata, ownership, and storage-usage operations |
| Storage-Service | 8092 | Internal file upload, retrieval, and deletion |
| Service Registry | 8761 | Service discovery using Eureka in the local architecture |
| Admin Server | 1111 | Monitoring in the local architecture |

Drive-Service communicates with Storage-Service through an internal HTTP client and shared internal authentication token. The deployment configuration can use a direct Storage-Service URL; Eureka and Spring Boot Admin are not required for the initial three-service deployment.

### Data and object storage

- **TiDB Cloud:** MySQL-compatible relational database service for application data. Auth-Service and Drive-Service use separate databases.
- **Cloudflare R2:** Object storage provider for uploaded file contents.
- **Local development:** H2 and local filesystem storage can be used where configured.

---

## 🛠️ Tech stack

**Backend**
- Java 21
- Spring Boot
- Spring Security
- Spring Web
- Spring Data JPA / Hibernate
- Spring Cloud Netflix Eureka
- Spring Boot Admin
- OAuth 2.0
- JWT with RSA
- BCrypt
- MySQL-compatible database (TiDB Cloud) and H2 for local configurations
- Maven

**Frontend**
- React 19
- TypeScript
- Vite
- CSS

**Infrastructure and tools**
- Docker
- Docker Compose (for local multi-container orchestration, where configured)
- TiDB Cloud
- Cloudflare R2
- Git and GitHub
- IntelliJ IDEA
- Postman
- npm

---

## 🔐 Security approach

Security is a core design concern in NexDrive.

- Passwords are hashed using BCrypt.
- JWT access tokens are signed using RSA keys.
- Refresh tokens support session renewal and rotation.
- Protected API endpoints require authentication.
- Drive-Service associates file metadata with the authenticated user and applies ownership checks.
- Drive-Service authenticates internal requests to Storage-Service.
- Storage-Service validates internal requests before performing file operations.
- Credentials and private keys must be supplied through secure runtime configuration, not committed to source control.

**Security goal:** a user must only be able to access and manage their own files. Cross-user isolation and end-to-end authorization checks remain part of the project's ongoing verification work.

---

## 📁 Project structure

The repository contains five Spring Boot services and one React frontend.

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

---

## ⚙️ Run locally

### Prerequisites
- Java 21 or later
- Node.js and npm
- Git
- MySQL or another database configured for the services (H2 may be used where configured)
- IntelliJ IDEA (recommended)

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure environment

Set required values in your IDE run configurations or local environment. Exact values depend on the selected database, storage provider, and local setup.

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `GOOGLE_CLIENT_ID` | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret |
| `NEXDRIVE_PUBLIC_KEY_PATH` | RSA public-key file path |
| `NEXDRIVE_PRIVATE_KEY_PATH` | RSA private-key file path (Auth-Service) |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | Shared internal Storage-Service authentication token |
| `DRIVE_STORAGE_URL` | Storage-Service base URL used by Drive-Service |
| `NEXDRIVE_FRONTEND_URL` | Frontend origin allowed by backend CORS configuration |
| `STORAGE_PROVIDER` | Storage provider selection, such as `filesystem` or `r2` |

For Cloudflare R2, configure the endpoint, region, bucket, access key, and secret key expected by Storage-Service. For TiDB Cloud, use the JDBC URL and credentials from your TiDB cluster. Keep all secrets outside source control.

**Never commit credentials, passwords, private keys, API tokens, or real environment-variable values.**

### 3. Start the backend services

Run each required service in a separate terminal, from the repository root.

**Service Registry** (when using Eureka locally)
```cmd
cd Service-Registry
mvnw.cmd spring-boot:run
```

**Auth-Service**
```cmd
cd Auth-Service
mvnw.cmd spring-boot:run
```

**Storage-Service**
```cmd
cd Storage-Service
mvnw.cmd spring-boot:run
```

**Drive-Service**
```cmd
cd Drive-Service
mvnw.cmd spring-boot:run
```

**Admin Server** (when using Spring Boot Admin locally)
```cmd
cd Admin-Server
mvnw.cmd spring-boot:run
```

### 4. Start the frontend

Open another terminal:

```cmd
cd drive-frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser.

---

## 🐳 Docker

Each application microservice has its own Dockerfile:

- `Auth-Service/Dockerfile`
- `Drive-Service/Dockerfile`
- `Storage-Service/Dockerfile`

This allows the services to be built and deployed independently. Configure each container with its required environment variables, service URLs, database connection, key files, and storage settings. Do not bake credentials or private keys into Docker images.

---

## 🔗 Local service URLs

| Component | URL |
|---|---|
| React Frontend | http://localhost:5173 |
| Drive-Service | http://localhost:8091 |
| Storage-Service | http://localhost:8092 |
| Auth-Service | http://localhost:8093 |
| Eureka Dashboard | http://localhost:8761 |
| Admin Server | http://localhost:1111 |

---

## 💾 Deployment status and data durability

Deployment preparation currently includes Dockerfiles for the three application services and configuration for external database and object-storage providers.

The planned deployment architecture is:
- React frontend hosted separately.
- Auth-Service, Drive-Service, and Storage-Service deployed as separate backend services.
- TiDB Cloud used for relational application data.
- Cloudflare R2 used for durable file-object storage.

**Deployment is not yet complete.** Live service URLs, production availability, backups, monitoring, and end-to-end production validation will be documented after deployment and verification.

For local development, H2 and filesystem storage may be used where configured. A local container filesystem should not be treated as durable production file storage unless persistent storage is explicitly configured.

---

## 🧪 Testing status

Development includes service-level automated tests and manual verification of core flows. Work is still ongoing on comprehensive cross-service and end-to-end verification.

Areas being verified include:
- Authentication and token-based API access.
- File upload, download, and deletion.
- Internal Storage-Service authentication.
- File ownership and cross-user access isolation.
- Upload-size and per-user quota enforcement.
- Frontend-to-backend integration.
- R2-backed object storage integration.

Passing individual service tests does not, by itself, establish production readiness.

---

## 🗺️ Roadmap

- [x] Microservices foundation and service discovery
- [x] User registration and authentication
- [x] JWT authentication with RSA
- [x] Refresh-token lifecycle
- [x] Google OAuth integration
- [x] Protected frontend routes
- [x] File and folder management
- [x] Grid and list workspace views
- [x] Search, filters, and sorting
- [x] PDF, image, and text-file previews
- [x] Upload progress feedback
- [x] Storage usage display
- [x] Configured per-file upload limit and per-user storage quota
- [x] Dockerfiles for Auth-Service, Drive-Service, and Storage-Service
- [x] TiDB Cloud database configuration
- [x] Cloudflare R2 storage integration
- [ ] Recent Files view
- [ ] Recycle Bin and restore workflow
- [ ] Rename and move operations
- [ ] Comprehensive cross-user security and integration testing
- [ ] Complete and verify production deployment
- [ ] Production monitoring, backups, and recovery validation

---

## 👨‍💻 Developer

**Harshal Darandale**

- GitHub: [@harshal-269](https://github.com/harshal-269)
- Repository: [NexDrive](https://github.com/harshal-269/NexDrive)

---

If you find the project interesting, feel free to explore the repository and follow its development.

**NexDrive — building secure and reliable cloud storage, one milestone at a time.**
