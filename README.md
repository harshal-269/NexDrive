# NexDrive 🚀

**A cloud-drive-style file management system built with Java 21, Spring Boot microservices, and React 19.**

NexDrive lets authenticated users upload, organize, preview, download, and manage files through a web-based workspace.

> **Status:** Actively under development. The current focus is improving the file-management experience and completing security and integration verification. The project is currently configured for local development and is not yet production-ready.

## Features

- User registration and login with JWT authentication
- Google OAuth 2.0 integration
- File upload, download, preview, and deletion
- Folder creation and navigation
- Grid and list views, search, filters, and sorting
- Upload progress and storage-usage display
- Configured limit of **10 MB per file** and **500 MiB per user**

## Architecture

NexDrive is organized as five Spring Boot services and a React frontend.

```text
NexDrive/
├── Admin-Server/       # Service monitoring
├── Auth-Service/       # Authentication and tokens
├── Drive-Service/      # File and folder management
├── Service-Registry/   # Eureka service discovery
├── Storage-Service/    # File storage operations
└── drive-frontend/     # React web application
```

**Request flow:** React frontend → Auth-Service / Drive-Service → Storage-Service  
Eureka provides service discovery, while Spring Boot Admin provides monitoring.

## Tech Stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA |
| Microservices | Spring Cloud Netflix Eureka, Spring Boot Admin |
| Authentication | JWT (RSA), BCrypt, Google OAuth 2.0 |
| Frontend | React 19, JavaScript, Vite, CSS |
| Database / Build | H2, Maven |
| Tools | Git, GitHub, IntelliJ IDEA, Postman |

## Security

- BCrypt password hashing and RSA-signed JWTs
- Refresh-token lifecycle and protected API routes
- User-associated file metadata and ownership checks
- Authenticated internal communication with Storage-Service

Cross-user isolation and end-to-end authorization checks remain part of ongoing verification.

## Run Locally

**Prerequisites:** Java 21+, Node.js, and npm.

1. Clone the repository:
   ```bash
   git clone https://github.com/harshal-269/NexDrive.git
   cd NexDrive
   ```
2. Configure the required environment variables and RSA key files for the services. Never commit secrets or private keys.
3. Start each backend service in a separate terminal using its Maven wrapper:
   ```cmd
   cd Service-Registry
   mvnw.cmd spring-boot:run
   ```
   Repeat for `Auth-Service`, `Storage-Service`, `Drive-Service`, and `Admin-Server`.
4. Start the frontend:
   ```cmd
   cd drive-frontend
   npm install
   npm run dev
   ```
5. Open **http://localhost:5173**.

| Service | Local URL |
|---|---|
| Frontend | http://localhost:5173 |
| Auth-Service | http://localhost:8093 |
| Drive-Service | http://localhost:8091 |
| Storage-Service | http://localhost:8092 |
| Eureka | http://localhost:8761 |
| Admin Server | http://localhost:1111 |

## Current Limitations

The current local setup uses H2 for application data and the local filesystem for uploaded files. Production use requires durable database and object storage, backups, secrets management, and deployment-specific security configuration.

Service-level tests and manual checks are in place; comprehensive cross-service and end-to-end verification is still ongoing. Passing individual tests does not establish production readiness.

## Roadmap

- [x] Microservices foundation, authentication, and service discovery
- [x] File and folder management
- [x] Search, filters, sorting, and workspace views
- [x] Supported file previews, upload progress, and storage usage
- [ ] Recent Files and Recycle Bin
- [ ] Rename and move operations
- [ ] Comprehensive security and integration testing
- [ ] Production database, object storage, and deployment

## Developer

**Harshal Darandale** · [GitHub](https://github.com/harshal-269)

[View the NexDrive repository](https://github.com/harshal-269/NexDrive)
