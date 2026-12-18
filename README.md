# NexDrive

**A cloud-based file management platform built with Spring Boot microservices and React.**

NexDrive provides a secure workspace to upload, organize, preview, download, and manage files through a modern web application.

[![Live Application](https://img.shields.io/badge/Live%20App-Open%20NexDrive-2563eb?style=for-the-badge)](https://nexdrive-20.vercel.app/drive)

[Live Application](https://nexdrive-20.vercel.app/drive) · [Source Code](https://github.com/harshal-269/NexDrive)

> **Try it live:** NexDrive is already deployed. Open the live application above to use it. The commands below are only for cloning the source code to your computer.

---

## Features

- Secure authentication with JWT and Google OAuth 2.0
- Upload, download, delete, and organize files and folders
- Search, filter, and sort files
- Preview supported files
- Track storage usage
- Cloudflare R2 object storage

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

## Technology Stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4.1.1 |
| Security | Spring Security, JWT/RSA, OAuth 2.0 |
| Persistence | Spring Data JPA, Hibernate |
| Microservices | OpenFeign, LoadBalancer, Netflix Eureka |
| Frontend | React 19, React Router 7, JavaScript |
| Database | TiDB Cloud |
| Object Storage | Cloudflare R2 |
| Deployment | Docker, Render, Vercel |

## Live Deployment

| Component | Platform | URL |
|---|---|---|
| Web Application | Vercel | [Open NexDrive](https://nexdrive-20.vercel.app/drive) |
| Auth-Service | Render | [Service URL](https://nexdrive-auth-service.onrender.com) |
| Drive-Service | Render | [Service URL](https://drive-service-919u.onrender.com) |
| Storage-Service | Render | [Service URL](https://nexdrive-storage-service-xjcn.onrender.com) |

> Render Free services may spin down after inactivity, so the first request can take a little longer.

---

## Clone the Repository

To get a copy of NexDrive on your local machine, run:

```bash
git clone https://github.com/harshal-269/NexDrive.git
cd NexDrive
```

That's it! You now have the project source code locally. To use NexDrive immediately, visit the [live application](https://nexdrive-20.vercel.app/drive).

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
