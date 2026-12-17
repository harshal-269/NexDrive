<!-- ======================= NEXDRIVE HEADER ======================= -->

<div align="center">

<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:0D1117,50:123B70,100:2563EB&height=220&section=header&text=NexDrive&fontSize=52&fontColor=FFFFFF&animation=fadeIn&fontAlignY=38&desc=Your%20files.%20Your%20space.%20Your%20control.&descAlignY=60&descSize=18" alt="NexDrive — Your files. Your space. Your control." />

<p>
  <a href="https://nexdrive-20.vercel.app/drive"><img src="https://img.shields.io/badge/OPEN_LIVE_APP-2563EB?style=for-the-badge&logo=vercel&logoColor=white" alt="Open NexDrive live application" /></a>
  <a href="https://github.com/harshal-269/NexDrive"><img src="https://img.shields.io/badge/SOURCE_CODE-161B22?style=for-the-badge&logo=github&logoColor=white" alt="NexDrive source code" /></a>
</p>

<img src="https://img.shields.io/badge/Status-Live-2EA44F?style=flat-square&logo=rocket&logoColor=white" alt="Live deployment status" />
<img src="https://img.shields.io/badge/Architecture-Microservices-2563EB?style=flat-square" alt="Microservices architecture" />
<img src="https://img.shields.io/badge/Backend-Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot backend" />

</div>

---

## 🌐 Live Application

**Try NexDrive:** [https://nexdrive-20.vercel.app/drive](https://nexdrive-20.vercel.app/drive)

The application frontend is deployed on **Vercel**. Its three Spring Boot backend services are deployed independently on **Render**.

| Component | Platform | URL |
|---|---|---|
| **NexDrive Web App** | Vercel | [Open application](https://nexdrive-20.vercel.app/drive) |
| Auth-Service | Render | [Open service](https://nexdrive-auth-service.onrender.com) · [Health](https://nexdrive-auth-service.onrender.com/actuator/health) |
| Drive-Service | Render | [Open service](https://drive-service-919u.onrender.com) · [Health](https://drive-service-919u.onrender.com/actuator/health) |
| Storage-Service | Render | [Open service](https://nexdrive-storage-service-xjcn.onrender.com) · [Health](https://nexdrive-storage-service-xjcn.onrender.com/actuator/health) |

> **Hosting note:** Backend services currently run on Render's Free plan. Free web services may spin down after inactivity and can take time to wake on the next request. External uptime monitoring is configured, but uninterrupted availability is not guaranteed.

---

## ✨ Features

### 📁 File management
- Upload, download, and delete files.
- Create and browse folders.
- Grid and list workspace views.
- Search, filter, and sort files.
- Previews for supported PDF, image, and text files.
- Upload progress feedback and storage-usage display.
- Configured **10 MB per-file upload limit** and **500 MiB per-user storage quota**.

### 🔐 Authentication and security
- User registration and login.
- JWT authentication using RSA keys.
- Access-token and refresh-token lifecycle with refresh-token rotation.
- Google OAuth 2.0 integration.
- BCrypt password hashing.
- Protected frontend routes and user-associated file ownership checks.
- Internal authentication between Drive-Service and Storage-Service.

### ☁️ Cloud infrastructure
- Three independently deployed Spring Boot application services.
- TiDB Cloud for relational data.
- Cloudflare R2 for object storage.
- Dockerfiles for Auth-Service, Drive-Service, and Storage-Service.
- Environment-based deployment configuration.

---

## 🏗️ System Architecture

NexDrive follows a microservices architecture that separates identity, file management, and object storage responsibilities.

```mermaid
flowchart TD
    USER[User / Browser] --> FRONTEND[React Frontend<br/>Vercel]
    FRONTEND --> AUTH[Auth-Service<br/>Spring Boot · Render]
    FRONTEND --> DRIVE[Drive-Service<br/>Spring Boot · Render]
    DRIVE --> STORAGE[Storage-Service<br/>Spring Boot · Render]
    AUTH --> AUTHDB[(TiDB Cloud<br/>Auth Database)]
    DRIVE --> DRIVEDB[(TiDB Cloud<br/>Drive Database)]
    STORAGE --> R2[(Cloudflare R2<br/>Object Storage)]
```

### Backend services

| Service | Local port | Responsibility |
|---|---:|---|
| **Auth-Service** | 8093 | Registration, login, JWT, refresh tokens, and Google OAuth |
| **Drive-Service** | 8091 | File/folder APIs, metadata, ownership, and storage-usage operations |
| **Storage-Service** | 8092 | Internal file upload, retrieval, and deletion |
| Service Registry | 8761 | Eureka service discovery for the local architecture |
| Admin Server | 1111 | Monitoring in the local architecture |

In the deployed setup, Drive-Service communicates with Storage-Service using its configured service URL and internal authentication. Eureka and Spring Boot Admin are part of the local architecture and are not required for the deployed three-service request path.

---

## 🛠️ Technology Stack

<div align="center">

**Backend Development**

<img src="https://skillicons.dev/icons?i=java,spring,maven&theme=dark" alt="Java, Spring Boot, and Maven" />

<p>
  <img src="https://img.shields.io/badge/Spring_Security-161B22?style=flat-square&logo=springsecurity&logoColor=6DB33F" alt="Spring Security" />
  <img src="https://img.shields.io/badge/Spring_Data_JPA-161B22?style=flat-square&logo=spring&logoColor=6DB33F" alt="Spring Data JPA" />
  <img src="https://img.shields.io/badge/Spring_Cloud_Eureka-161B22?style=flat-square&logo=spring&logoColor=6DB33F" alt="Spring Cloud Netflix Eureka" />
  <img src="https://img.shields.io/badge/OpenFeign-161B22?style=flat-square" alt="OpenFeign" />
  <img src="https://img.shields.io/badge/JWT_RSA-161B22?style=flat-square&logo=jsonwebtokens&logoColor=white" alt="JWT with RSA" />
  <img src="https://img.shields.io/badge/OAuth_2.0-161B22?style=flat-square&logo=oauth&logoColor=white" alt="OAuth 2.0" />
</p>

**Frontend Development**

<img src="https://skillicons.dev/icons?i=react,vite&theme=dark" alt="React and Vite" />

**Database & Object Storage**

<img src="https://skillicons.dev/icons?i=mysql&theme=dark" alt="MySQL" />

<p>
  <img src="https://img.shields.io/badge/TiDB_Cloud-161B22?style=flat-square&logo=tidb&logoColor=white" alt="TiDB Cloud" />
  <img src="https://img.shields.io/badge/Cloudflare_R2-161B22?style=flat-square&logo=cloudflare&logoColor=F38020" alt="Cloudflare R2" />
  <img src="https://img.shields.io/badge/AWS_SDK_S3-161B22?style=flat-square&logo=amazons3&logoColor=569A31" alt="AWS SDK for S3" />
  <img src="https://img.shields.io/badge/H2-161B22?style=flat-square" alt="H2 Database" />
</p>

**DevOps & Deployment**

<img src="https://skillicons.dev/icons?i=docker,git,github,vercel&theme=dark" alt="Docker, Git, GitHub, and Vercel" />

<p>
  <img src="https://img.shields.io/badge/Render-161B22?style=flat-square&logo=render&logoColor=white" alt="Render" />
  <img src="https://img.shields.io/badge/IntelliJ_IDEA-161B22?style=flat-square&logo=intellijidea&logoColor=white" alt="IntelliJ IDEA" />
  <img src="https://img.shields.io/badge/Postman-161B22?style=flat-square&logo=postman&logoColor=FF6C37" alt="Postman" />
</p>

</div>

---

## 📂 Project Structure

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

## ⚙️ Run Locally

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

### 2. Configure environment variables

Set the required values in your IDE run configurations or local environment. Exact names and requirements depend on each service's configuration.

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
| `NEXDRIVE_FRONTEND_URL` | Frontend origin used by backend CORS configuration |

For Cloudflare R2, configure the endpoint, region, bucket, access key, and secret key expected by Storage-Service. For TiDB Cloud, use the JDBC URL and credentials from your own cluster.

**Never commit passwords, API tokens, private keys, or real environment-variable values.**

### 3. Start the backend services

Run each service in a separate terminal. Start Service Registry first only if you are using Eureka locally.

**Service Registry (optional for local Eureka setup)**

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

**Admin Server (optional local monitoring)**

```cmd
cd Admin-Server
mvnw.cmd spring-boot:run
```

### 4. Start the frontend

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

Build and deploy services independently. Provide each container with its required environment variables, service URLs, database connection, key files, and storage settings. Never bake credentials or private keys into Docker images.

---

## 🧪 Verification

The deployed frontend and all three backend services are online. Use the health-check links in the [Live Application](#-live-application) section to inspect backend health.

When developing or changing the application, verify:
- Authentication and token refresh.
- Folder creation and browsing.
- File upload, download, preview, and deletion.
- Internal authentication between Drive-Service and Storage-Service.
- User ownership and cross-user access isolation.
- Upload-size and per-user quota enforcement.
- R2-backed object storage operations.

A healthy service endpoint does not, by itself, prove every end-to-end application flow.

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
- [x] Upload progress feedback and storage-usage display
- [x] Configured per-file upload limit and per-user storage quota
- [x] Dockerfiles for the three application services
- [x] TiDB Cloud database configuration
- [x] Cloudflare R2 storage integration
- [x] Frontend deployment on Vercel
- [x] Auth-Service, Drive-Service, and Storage-Service deployment on Render
- [ ] Recent Files view
- [ ] Recycle Bin and restore workflow
- [ ] Rename and move operations
- [ ] Comprehensive cross-user security and integration testing
- [ ] Production backups and recovery validation

---

## 👨‍💻 Developer

<div align="center">

**Harshal Darandale**

<a href="https://github.com/harshal-269"><img src="https://img.shields.io/badge/GitHub-161B22?style=for-the-badge&logo=github&logoColor=white" alt="GitHub profile" /></a>
<a href="https://harshal20-portfolio.vercel.app/"><img src="https://img.shields.io/badge/Portfolio-2563EB?style=for-the-badge&logo=vercel&logoColor=white" alt="Developer portfolio" /></a>
<a href="https://leetcode.com/u/harshal-269/"><img src="https://img.shields.io/badge/LeetCode-161B22?style=for-the-badge&logo=leetcode&logoColor=FFA116" alt="LeetCode profile" /></a>

**Built with curiosity, consistency, and a passion for software engineering.**

</div>

<img width="100%" src="https://capsule-render.vercel.app/api?type=waving&color=0:0D1117,50:123B70,100:2563EB&height=110&section=footer" alt="NexDrive footer" />
