# NexDrive 🚀
### Your files. Your space. Your control.

NexDrive is a cloud-drive-style file management application built with **Java 21, Spring Boot microservices, and React 19**. It lets authenticated users upload, organize, preview, download, and manage files through a web-based workspace.

> **Project status:** Actively under development. The current focus is improving the file-management experience, strengthening isolation and reliability, and completing integration testing. This repository is currently configured for local development; it is not yet presented as a production-ready cloud storage service.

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

### Architecture and monitoring
- Spring Boot microservices.
- Service discovery with Netflix Eureka.
- Centralized service monitoring with Spring Boot Admin.
- Separate authentication, drive-management, and file-storage services.

---

## 🏗️ Architecture

NexDrive uses a React frontend backed by independently running Spring Boot services.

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
                                  File Object Storage

             Service Registry (8761)     Admin Server (1111)
                  Eureka                    Monitoring
```

### Backend services

| Service | Port | Responsibility |
|---|---:|---|
| Auth-Service | 8093 | Registration, login, JWT, refresh tokens, and Google OAuth |
| Drive-Service | 8091 | File/folder APIs, metadata, ownership and storage-usage operations |
| Storage-Service | 8092 | Internal file upload, retrieval, and deletion |
| Service Registry | 8761 | Service discovery using Eureka |
| Admin Server | 1111 | Monitoring registered services |

---

## 🛠️ Tech stack

**Backend**
- Java 21
- Spring Boot
- Spring Security
- Spring Web
- Spring Data JPA
- Spring Cloud Netflix Eureka
- Spring Boot Admin
- OAuth 2.0
- JWT with RSA
- BCrypt
- H2 Database
- Maven

**Frontend**
- React 19
- JavaScript
- Vite
- CSS

**Tools**
- IntelliJ IDEA
- Git and GitHub
- Postman
- npm

---

## 🔐 Security approach

Security is a core design concern in NexDrive.

- Passwords are hashed using BCrypt.
- JWT access tokens are signed using RSA keys.
- Refresh tokens support session renewal.
- Protected API endpoints require authentication.
- Drive-Service associates file metadata with the authenticated user and applies ownership checks.
- Drive-Service authenticates internal requests to Storage-Service.
- Storage-Service validates internal requests before performing file operations.

**Security goal:** a user must only be able to access and manage their own files. Cross-user isolation and end-to-end authorization checks remain part of the project's ongoing verification work.

---

## 📁 Project structure

The repository is organized into five independent Spring Boot services and one React frontend. Each backend service follows the standard Maven source layout, with application code, resources, and tests separated.

```text
NexDrive-Microservices/
│
├── Admin-Server/
│   ├── .mvn/wrapper/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/hdev/Admin_Server/
│   │   │   │   ├── config/
│   │   │   │   └── AdminServerApplication.java
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Auth-Service/
│   ├── .mvn/wrapper/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/nexdrive/auth/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── handler/
│   │   │   │   ├── model/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── .env.example
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Drive-Service/
│   ├── .mvn/wrapper/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/hdev/Drive_Service/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── model/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Service-Registry/
│   ├── .mvn/wrapper/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Storage-Service/
│   ├── .mvn/wrapper/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/hdev/Storage_Service/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── repo/
│   │   │   │   ├── security/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── drive-frontend/
│   ├── public/
│   ├── src/
│   │   ├── api/
│   │   ├── auth/
│   │   ├── components/
│   │   │   ├── auth/
│   │   │   ├── explorer/
│   │   │   └── ui/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── styles/
│   │   ├── utils/
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── .env.example
│   ├── package.json
│   ├── package-lock.json
│   └── vite.config.js
│
├── .gitignore
└── README.md
```

> The tree highlights the main source layout and key package directories; it omits individual files within some packages to keep the README readable.

---

## ⚙️ Run locally

### Prerequisites
- Java 21 or later
- Node.js and npm
- Git
- IntelliJ IDEA (recommended)

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure environment

Set the required values in your IDE run configurations or local environment. The exact values depend on your local setup.

| Variable | Purpose |
|---|---|
| `GOOGLE_CLIENT_ID` | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret |
| `EUREKA_USERNAME` | Eureka authentication username |
| `EUREKA_PASSWORD` | Eureka authentication password |
| `NEXDRIVE_MONITOR_USERNAME` | Monitoring authentication username |
| `NEXDRIVE_MONITOR_PASSWORD` | Monitoring authentication password |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | Internal Storage-Service authentication token |

Configure RSA private/public key files at the locations expected by Auth-Service and Drive-Service.

**Never commit credentials, passwords, private keys, or real environment-variable values.**

### 3. Start the backend services

Run each service in a separate terminal, from the repository root:

**Service Registry**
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

**Admin Server**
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

## 💾 Data storage and deployment notes

- H2 file-based databases are used for application data in the current local setup.
- Storage-Service stores uploaded file objects on the local filesystem.
- RSA key files are maintained separately from source code.
- Runtime data and sensitive configuration should remain outside Git.

The current configuration is intended for local development. A production deployment requires durable managed database and object-storage infrastructure, backups, secrets management, monitoring, and deployment-specific security configuration.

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
- [ ] Recent Files view
- [ ] Recycle Bin and restore workflow
- [ ] Rename and move operations
- [ ] Comprehensive cross-user security and integration testing
- [ ] Production database and persistent object storage
- [ ] Production deployment, monitoring, and recovery validation

---

## 👨‍💻 Developer

**Harshal Darandale**

- GitHub: [@harshal-269](https://github.com/harshal-269)
- Repository: [NexDrive](https://github.com/harshal-269/NexDrive)

---

If you find the project interesting, feel free to explore the repository and follow its development.

**NexDrive — building secure and reliable cloud storage, one milestone at a time.**
