# NexDrive

<p align="center">
  <strong>A cloud-based file management platform built with Spring Boot microservices and React.</strong>
</p>

<p align="center">
  <a href="https://nexdrive-20.vercel.app/drive">
    <img src="https://img.shields.io/badge/Live%20Demo-Open%20NexDrive-2563EB?style=for-the-badge" alt="Live Demo" />
  </a>
  <a href="https://github.com/harshal-269/NexDrive">
    <img src="https://img.shields.io/badge/Source-GitHub-181717?style=for-the-badge&logo=github" alt="Source Code" />
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black" alt="React 19" />
  <img src="https://img.shields.io/badge/Architecture-Microservices-64748B" alt="Microservices" />
</p>

NexDrive is a web-based file management application for securely storing, organizing, finding, and accessing files. It uses a **Spring Boot microservices backend** and a **React frontend**, with cloud object storage for file data.

The project demonstrates practical full-stack engineering concepts including service separation, API communication, authentication, persistence, and cloud deployment.

> **Try the deployed application:** [https://nexdrive-20.vercel.app/drive](https://nexdrive-20.vercel.app/drive)

---

## Table of Contents

- [Project Overview](#project-overview)
- [Key Features](#key-features)
- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Services](#services)
- [Deployment](#deployment)
- [Documentation](#documentation)
- [Run Locally](#run-locally)
- [Repository Structure](#repository-structure)
- [Engineering Focus](#engineering-focus)
- [Author](#author)

---

## Project Overview

NexDrive is designed around a clear separation of responsibilities:

- The frontend provides the user-facing file management experience.
- Authentication is handled by a dedicated Auth Service.
- Drive operations and file metadata are handled by the Drive Service.
- Binary file storage is delegated to the Storage Service.
- Service discovery and inter-service communication support the distributed backend.

This structure keeps user-facing operations, identity management, metadata management, and object storage concerns separated instead of placing everything in one backend application.

## Key Features

- **Authentication:** JWT-based authentication and Google OAuth 2.0 sign-in.
- **File management:** Upload, download, and delete files.
- **Folder organization:** Create and manage folders and navigate folder hierarchies.
- **File discovery:** Search and organize files in the drive interface.
- **File previews:** Preview supported file types in the application.
- **Storage visibility:** View storage usage and quota information.
- **Recycle Bin:** Move deleted items to the Recycle Bin and manage them there.
- **Cloud object storage:** Store file objects using Cloudflare R2.

*Available previews and file handling depend on the file type supported by the application.*

## Architecture

The application follows a microservices-based architecture. The frontend communicates with backend services through their APIs; the Drive Service delegates binary object operations to the Storage Service.

```mermaid
flowchart TD
    USER[User / Browser] --> WEB[React Frontend]
    WEB --> AUTH[Auth Service]
    WEB --> DRIVE[Drive Service]
    DRIVE -->|OpenFeign| STORAGE[Storage Service]
    AUTH --> AUTHDB[(TiDB Cloud)]
    DRIVE --> DRIVEDB[(TiDB Cloud)]
    STORAGE --> R2[(Cloudflare R2)]
    REG[Service Registry] -. Service Discovery .-> AUTH
    REG -. Service Discovery .-> DRIVE
    REG -. Service Discovery .-> STORAGE
```

### Main responsibilities

| Component | Responsibility |
|---|---|
| React Frontend | User interface, navigation, and drive interactions |
| Auth Service | Authentication and identity-related operations |
| Drive Service | File and folder operations, metadata, and storage quota management |
| Storage Service | Binary object storage operations |
| Service Registry | Service registration and discovery |
| TiDB Cloud | Relational data persistence |
| Cloudflare R2 | Object storage for uploaded files |

## Technology Stack

| Layer | Technologies |
|---|---|
| Language | Java 21, JavaScript |
| Backend Framework | Spring Boot 4.1.1 |
| Security | Spring Security, JWT, RSA-based token security, Google OAuth 2.0 |
| Data Access | Spring Data JPA, Hibernate |
| Microservices Communication | Spring Cloud OpenFeign, LoadBalancer |
| Service Discovery | Netflix Eureka |
| Frontend | React 19, React Router 7 |
| Database | TiDB Cloud |
| Object Storage | Cloudflare R2 |
| Containerization | Docker |
| Deployment | Render, Vercel |

## Services

| Service | Purpose |
|---|---|
| **Auth-Service** | Handles authentication-related functionality |
| **Drive-Service** | Manages drive operations, folders, file metadata, and storage usage |
| **Storage-Service** | Handles file object storage and retrieval |
| **Service-Registry** | Supports service registration and discovery |
| **Admin-Server** | Administrative service component in the backend repository |

## Deployment

The application is deployed across separate frontend and backend services.

| Component | Hosting | Link |
|---|---|---|
| Web Application | Vercel | [Open NexDrive](https://nexdrive-20.vercel.app/drive) |
| Auth Service | Render | [Service URL](https://nexdrive-auth-service.onrender.com) |
| Drive Service | Render | [Service URL](https://drive-service-919u.onrender.com) |
| Storage Service | Render | [Service URL](https://nexdrive-storage-service-xjcn.onrender.com) |

**Note:** Services hosted on Render's free tier may spin down after inactivity. The first request after an idle period can take longer while the service starts.

## Documentation

Detailed technical documentation is available in the [docs/](docs/) directory.

| Guide | Description |
|---|---|
| [Architecture](docs/architecture.md) | Service boundaries, communication paths and system architecture |
| [API Reference](docs/api-reference.md) | Auth, Drive and internal Storage API routes |
| [Data Model](docs/data-model.md) | JPA entities, relationships and metadata ownership |
| [Authentication Flow](docs/authentication-flow.md) | Email verification, JWT lifecycle, refresh, logout and Google OAuth |
| [File Upload Flow](docs/file-upload-flow.md) | Validation, upload/download, Recycle Bin and storage providers |
| [Configuration Reference](docs/configuration.md) | Environment variables and service configuration |
| [Local Development](docs/local-development.md) | Prerequisites, startup, tests and troubleshooting |

The guides are maintained against the repository source. Verify hosting dashboards and deployed environment settings separately; never commit secrets or private keys.

## Run Locally

### Prerequisites

- Java 21
- Node.js and npm
- Git
- Access to the required database and object-storage configuration

### 1. Clone the repository

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

### 2. Configure the backend

Configure the required environment variables and service settings for the database, authentication, and object storage before starting the backend services. Keep credentials and secrets out of source control.

Start the backend services from their respective project directories using the included Maven wrapper:

```bash
./mvnw spring-boot:run
```

On Windows Command Prompt, use:

```cmd
mvnw.cmd spring-boot:run
```

### 3. Start the frontend

Open a terminal in the frontend directory:

```bash
cd drive-frontend
npm install
npm run dev
```

Use the local URL printed by Vite in the terminal.

> **Configuration note:** Each backend service has its own configuration. Make sure the service URLs, database settings, authentication settings, and storage-provider credentials match your local environment. Never commit production secrets or API keys.

## Repository Structure

```text
NexDrive/
├── Admin-Server/
├── Auth-Service/
├── Drive-Service/
├── Service-Registry/
├── Storage-Service/
└── drive-frontend/
```

## Engineering Focus

NexDrive is an ongoing project focused on applying backend and full-stack engineering practices in a distributed application:

- Separating services by business responsibility.
- Securing API access with authentication.
- Communicating between backend services.
- Separating file metadata from binary object storage.
- Managing file and folder operations through REST APIs.
- Deploying frontend and backend components independently.

The repository reflects an actively developed project; it should not be interpreted as a claim of production-scale readiness.

## Author

**Harshal Darandale**  
AI & Data Science Student | Java Full-Stack Developer

- GitHub: [@harshal-269](https://github.com/harshal-269)
- Portfolio: [harshal20-portfolio.vercel.app](https://harshal20-portfolio.vercel.app/)
- LeetCode: [harshal-269](https://leetcode.com/u/harshal-269/)

---

<p align="center">
  <sub>Built with Java, Spring Boot, React, and a focus on learning and engineering practical software systems.</sub>
</p>
