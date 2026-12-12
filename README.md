# NexDrive 🚀
### Your Digital World, Safely Stored.

**NexDrive** is a cloud-drive-style file management application built using **Java, Spring Boot Microservices, and React**.

It provides a platform for users to upload, download, organize, and manage their files through a modern web interface, supported by an authentication system and a distributed backend architecture.

> Currently under active development, with a focus on security, reliability, and production readiness.

---

## ✨ Features

### File Management
- Upload and download files.
- Create and manage folders.
- Browse files and folders.
- Delete files and folders.
- Grid and list views.
- File type identification.
- Centralized file object storage.

### Authentication & Security
- User registration and login.
- BCrypt password hashing.
- JWT-based authentication using RSA keys.
- Access-token and refresh-token lifecycle.
- Refresh-token rotation and logout.
- Google OAuth 2.0 integration.
- Protected frontend routes.
- User-based file ownership.
- Internal authentication between Drive-Service and Storage-Service.
- Secured service monitoring and discovery endpoints.

### Architecture & Monitoring
- Microservices-based backend.
- Service discovery using Netflix Eureka.
- Centralized monitoring using Spring Boot Admin.
- Separate authentication, file management, and storage services.

---

## 🏗️ System Architecture

NexDrive follows a microservices architecture consisting of five Spring Boot backend services and a React frontend.

```text
                      React Frontend
                        (5173)
                           |
              +------------+------------+
              |                         |
              v                         v
         Auth-Service              Drive-Service
           (8093)                    (8091)
              |                         |
              |                         |
              v                         v
        Authentication            Storage-Service
          & JWT                       (8092)
                                      |
                                      v
                                File Object Storage


             Service Registry (8761)
                      |
              Service Discovery
                      |
               Admin Server (1111)
                 Monitoring
```

### Backend Services

| Service | Port | Responsibility |
|---|---:|---|
| Auth-Service | 8093 | Registration, login, JWT, refresh tokens and Google OAuth |
| Drive-Service | 8091 | File and folder management, user authorization and metadata |
| Storage-Service | 8092 | Internal file upload, retrieval and deletion |
| Service Registry | 8761 | Service discovery using Eureka |
| Admin Server | 1111 | Monitoring registered microservices |

---

## 🛠️ Tech Stack

### Backend
- Java 21
- Spring Boot
- Spring Security
- Spring Web
- Spring Data JPA
- Spring Cloud Netflix Eureka
- Spring Boot Admin
- OAuth 2.0
- JWT / RSA
- BCrypt
- H2 Database
- Maven

### Frontend
- React 19
- JavaScript
- Vite
- CSS

### Development Tools
- IntelliJ IDEA
- Git and GitHub
- Postman
- npm

---

## 🔐 Security Architecture

Security is a core part of NexDrive.

### Authentication
- Passwords are hashed using BCrypt.
- JWT access tokens are signed using RSA keys.
- Refresh tokens support session renewal.
- Google OAuth 2.0 provides an additional login option.

### Authorization
- Protected API endpoints require authentication.
- File ownership is associated with authenticated users.
- User-specific file access is enforced through the Drive-Service.

### Internal Service Security
- Drive-Service communicates with Storage-Service using an internal authentication token.
- Storage-Service validates internal requests before allowing file operations.
- Service Registry and monitoring access have authentication configurations.

**Security objective:** Users should only be able to access and manage their own files.

---

## 📁 Project Structure

```text
NexDrive-Microservices/
│
├── Admin-Server/
│
├── Auth-Service/
│   └── src/
│       ├── main/
│       └── test/
│
├── Drive-Service/
│   └── src/
│
├── Service-Registry/
│
├── Storage-Service/
│
├── drive-frontend/
│   ├── public/
│   ├── src/
│   │   ├── api/
│   │   ├── auth/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── services/
│   │   └── styles/
│   ├── package.json
│   └── vite.config.js
│
├── secrets/              # Local RSA keys; never commit
├── .gitignore
└── README.md
```

---

## ⚙️ Getting Started

### Prerequisites

- Java 21 or later
- Node.js and npm
- Git
- IntelliJ IDEA (recommended)

### 1. Clone the Repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure Environment Variables

Configure the required environment variables in your IDE run configurations or deployment environment.

| Variable | Purpose |
|---|---|
| `GOOGLE_CLIENT_ID` | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | Google OAuth client secret |
| `EUREKA_USERNAME` | Eureka authentication username |
| `EUREKA_PASSWORD` | Eureka authentication password |
| `NEXDRIVE_MONITOR_USERNAME` | Monitoring authentication username |
| `NEXDRIVE_MONITOR_PASSWORD` | Monitoring authentication password |
| `NEXDRIVE_STORAGE_INTERNAL_TOKEN` | Internal Storage-Service authentication token |

Configure the RSA private and public key files at the paths expected by Auth-Service and Drive-Service.

**Important:** Never commit API credentials, passwords, private keys, or actual environment-variable values to GitHub.

### 3. Start Backend Services

Start each service in a separate terminal.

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

### 4. Start Frontend

Open another terminal:

```cmd
cd drive-frontend
npm install
npm run dev
```

Open the application:

**http://localhost:5173**

---

## 🔗 Service URLs

| Component | URL |
|---|---|
| React Frontend | http://localhost:5173 |
| Drive-Service | http://localhost:8091 |
| Storage-Service | http://localhost:8092 |
| Auth-Service | http://localhost:8093 |
| Eureka Dashboard | http://localhost:8761 |
| Admin Server | http://localhost:1111 |

---

## 💾 Data Storage

- H2 file-based databases are configured for application data.
- Storage-Service stores uploaded file objects on the local filesystem.
- RSA key files are maintained separately from source code.
- Local runtime data and sensitive configuration should remain outside Git.

> The current configuration is intended for local development. Production deployment requires appropriate persistent database and file storage infrastructure.

---

## 🧪 Testing & Verification

The following functionality has been manually verified during development:

- User authentication and JWT-based access.
- User-specific file access.
- Storage-Service internal authentication.
- Unauthorized internal requests are rejected.
- File upload, download, and deletion through Storage-Service.
- Service security configuration and backend compilation.

Automated unit, integration, security, and end-to-end test coverage is still being developed.

---

## 🚧 Development Roadmap

NexDrive is actively being developed toward production readiness.

- [x] Microservices architecture
- [x] User authentication and registration
- [x] JWT authentication with RSA
- [x] Refresh-token lifecycle
- [x] Google OAuth integration
- [x] Protected frontend routes
- [x] Internal Storage-Service authentication
- [x] Service discovery and monitoring security configuration
- [x] Basic storage upload/download/delete lifecycle
- [ ] File type and content validation
- [ ] Maximum upload size restrictions
- [ ] Per-user storage quotas
- [ ] Advanced storage reliability and recovery
- [ ] Database migrations and hardening
- [ ] Comprehensive automated testing
- [ ] Production deployment and monitoring
- [ ] Final security and performance audit

---

## 👨‍💻 Developer

**Harshal Darandale**

- GitHub: [@harshal-269](https://github.com/harshal-269)
- Project Repository: [NexDrive](https://github.com/harshal-269/NexDrive)

---

⭐ If you find this project interesting, consider giving the repository a star!

**NexDrive — Building secure and reliable cloud storage, one milestone at a time.**