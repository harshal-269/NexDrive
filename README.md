# NexDrive 🚀

### Your files. Your space. Your control.

NexDrive is a cloud-drive-style file management application built with **Java 21, Spring Boot microservices, and React 19**. It gives authenticated users a web workspace to upload, organize, preview, download, and manage files.

<p align="center">
  <a href="https://nexdrive-20.vercel.app"><strong>🌐 Live Application</strong></a>
  &nbsp;•&nbsp;
  <a href="https://github.com/harshal-269/NexDrive"><strong>📦 Source Code</strong></a>
</p>

> **Project status: Deployed and live.** The frontend is hosted on Vercel, while Auth-Service, Drive-Service, and Storage-Service run as separate Render services. The application uses TiDB Cloud for relational data and Cloudflare R2 for object storage. Availability and cold-start times depend on the hosting plan.

---

## ✨ Features

### File workspace
- User registration and login.
- Upload and download files.
- Create and browse folders.
- Delete files and folders.
- Grid and list views.
- Search, filter, and sort files.
- In-app previews for supported PDF, image, and text-based files.
- Upload progress feedback and storage-usage display.
- Configured upload limit of **10 MB per file** and storage quota of **500 MiB per user**.

### Authentication and security
- BCrypt password hashing.
- JWT authentication using RSA keys.
- Access-token and refresh-token lifecycle, including refresh-token rotation and logout.
- Google OAuth 2.0 integration.
- Protected frontend routes and user-associated file ownership checks.
- Internal authentication between Drive-Service and Storage-Service.

### Infrastructure
- Independently deployable Spring Boot services with Dockerfiles.
- TiDB Cloud for MySQL-compatible relational data.
- Cloudflare R2 for object storage.
- Environment-based deployment configuration.
- Local H2 and filesystem options where configured.

---

## 🌐 Live deployment

| Component | Hosting | Live URL |
|---|---|---|
| React Frontend | Vercel | [nexdrive-20.vercel.app](https://nexdrive-20.vercel.app) |
| Auth-Service | Render | [nexdrive-auth-service.onrender.com](https://nexdrive-auth-service.onrender.com) |
| Drive-Service | Render | [drive-service-919u.onrender.com](https://drive-service-919u.onrender.com) |
| Storage-Service | Render | [nexdrive-storage-service-xjcn.onrender.com](https://nexdrive-storage-service-xjcn.onrender.com) |

### Backend health checks

| Service | Health endpoint |
|---|---|
| Auth-Service | [Check health](https://nexdrive-auth-service.onrender.com/actuator/health) |
| Drive-Service | [Check health](https://drive-service-919u.onrender.com/actuator/health) |
| Storage-Service | [Check health](https://nexdrive-storage-service-xjcn.onrender.com/actuator/health) |

Health endpoints report service health; they do not independently verify every end-to-end application flow.

**Hosting note:** The backend services currently use Render's Free plan. Free web services can spin down after inactivity and may take time to wake on the next request. External uptime monitoring is configured, but uninterrupted availability is not guaranteed.

---

## 🏗️ Architecture

NexDrive uses a React frontend backed by three independently deployed Spring Boot services.

```mermaid
flowchart TD
    U[User / Browser] --> FE[React Frontend - Vercel]
    FE --> AUTH[Auth-Service - Render]
    FE --> DRIVE[Drive-Service - Render]
    DRIVE --> STORAGE[Storage-Service - Render]
    AUTH --> AUTHDB[(TiDB Cloud - Auth DB)]
    DRIVE --> DRIVEDB[(TiDB Cloud - Drive DB)]
    STORAGE --> R2[(Cloudflare R2 - Object Storage)]
```

### Backend services

| Service | Local port | Responsibility |
|---|---:|---|
| Auth-Service | 8093 | Registration, login, JWT, refresh tokens, and Google OAuth |
| Drive-Service | 8091 | File/folder APIs, metadata, ownership, and storage-usage operations |
| Storage-Service | 8092 | Internal file upload, retrieval, and deletion |
| Service Registry | 8761 | Eureka service discovery for the local architecture |
| Admin Server | 1111 | Monitoring in the local architecture |

Drive-Service communicates with Storage-Service through an internal HTTP client and shared internal authentication token. The deployed three-service setup uses a direct Storage-Service URL; Eureka and Spring Boot Admin are not required for this deployment.

### Data and object storage
- **TiDB Cloud:** MySQL-compatible relational database service. Auth-Service and Drive-Service use separate databases.
- **Cloudflare R2:** Object storage for uploaded file contents.
- **Local development:** H2 and local filesystem storage can be used where configured.

---

## 🛠️ Tech stack

**Backend**
- Java 21, Spring Boot 4.1.1
- Spring Security, Spring Data JPA / Hibernate
- Spring Cloud Netflix Eureka, OpenFeign
- OAuth 2.0, JWT with RSA, BCrypt
- Maven

**Frontend**
- React 19
- Vite
- CSS

**Database and storage**
- TiDB Cloud (MySQL-compatible)
- H2 (local configuration)
- Cloudflare R2
- AWS SDK for S3-compatible object storage

**Deployment and tools**
- Docker, Render, Vercel
- Git, GitHub, IntelliJ IDEA, Postman, npm

---

## 🔐 Security

- Passwords are hashed using BCrypt.
- JWT access tokens are signed using RSA keys.
- Refresh tokens support session renewal and rotation.
- Protected API endpoints require authentication.
- Drive-Service associates file metadata with the authenticated user and applies ownership checks.
- Drive-Service authenticates internal requests to Storage-Service.
- Storage-Service validates internal requests before performing file operations.
- Credentials and private keys are supplied through secure runtime configuration and must not be committed to source control.

The project is designed to keep each user's files isolated. Cross-user authorization and end-to-end security checks remain important areas for continued verification.

---

## 📁 Project structure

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
- A database configured for the services (H2 may be used where configured)
- IntelliJ IDEA (recommended)

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure environment

Set required values in your IDE run configurations or local environment. Exact values depend on your database, storage provider, and local setup.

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

For Cloudflare R2, configure the endpoint, region, bucket, access key, and secret key expected by Storage-Service. For TiDB Cloud, use the JDBC URL and credentials from your TiDB cluster.

**Never commit credentials, passwords, private keys, API tokens, or real environment-variable values.**

### 3. Start the backend services

Run each required service in a separate terminal. Start the Service Registry first only if using Eureka locally.

**Service Registry** (optional for local Eureka setup)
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

**Admin Server** (optional local monitoring)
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

Open [http://localhost:5173](http://localhost:5173) in your browser.

---

## 🐳 Docker

Each application microservice has its own Dockerfile:

- `Auth-Service/Dockerfile`
- `Drive-Service/Dockerfile`
- `Storage-Service/Dockerfile`

Build and deploy the services independently. Supply each container with its required environment variables, service URLs, database connection, key files, and storage settings. Do not bake credentials or private keys into Docker images.

---

## 🧪 Verification

The deployed application has been brought online with the frontend and all three backend services. The health endpoints are listed in the [Live deployment](#-live-deployment) section.

Core application flows to verify when making changes include authentication, folder management, file upload/download/deletion, internal Storage-Service authentication, user ownership, quota enforcement, and R2-backed object storage. A healthy service endpoint does not, by itself, prove every application flow is working.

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
- [x] Upload progress feedback and storage usage display
- [x] Configured per-file upload limit and per-user storage quota
- [x] Dockerfiles for Auth-Service, Drive-Service, and Storage-Service
- [x] TiDB Cloud database configuration
- [x] Cloudflare R2 storage integration
- [x] Frontend deployment on Vercel
- [x] Auth-Service, Drive-Service, and Storage-Service deployment on Render
- [ ] Recent Files view
- [ ] Recycle Bin and restore workflow
- [ ] Rename and move operations
- [ ] Comprehensive cross-user security and integration testing
- [ ] Production monitoring, backups, and recovery validation

---

## 👨‍💻 Developer

**Harshal Darandale**

- GitHub: [@harshal-269](https://github.com/harshal-269)
- Repository: [NexDrive](https://github.com/harshal-269/NexDrive)
- Live application: [NexDrive](https://nexdrive-20.vercel.app)

If you find the project interesting, feel free to explore the repository and follow its development.

**NexDrive — your files, your space, your control.**
