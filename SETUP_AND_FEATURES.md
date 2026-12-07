# PAT Career OS — Setup, Credentials & Feature Architecture

## Overview
**PAT Career OS** is an enterprise-grade Campus Recruitment & Career Operating System built with **Java 21 + Spring Boot 3.3.5 + MySQL 8** and **React 19 + Vite + Recharts + Lucide**.

---

## Local Setup Instructions

### 1. Prerequisites
- **Java JDK 21+**
- **Apache Maven 3.8+**
- **MySQL 8.0+** (or configure `DB_URL` / `SPRING_DATASOURCE_URL`)
- **Node.js 20+** and **npm**

### 2. Environment Configuration
Copy `.env.example` to `.env` (or export variables in your shell):
- `DB_URL` (default: `jdbc:mysql://localhost:3306/recruitment_system?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true`)
- `DB_USERNAME` / `DB_PASSWORD`
- `JWT_SECRET` (32+ char secret)
- `SMTP_USERNAME` / `SMTP_PASSWORD` *(optional — gracefully falls back to console/DB logs if omitted)*
- `GEMINI_API_KEY` or `OPENAI_API_KEY` *(optional — deterministic TF-IDF ATS engine works 100% offline)*
- `CORS_ALLOWED_ORIGINS` (e.g. `http://localhost:5173`)

### 3. Run Spring Boot Backend
```bash
mvn clean spring-boot:run
```
- Backend runs on `http://localhost:8080`
- Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- On first startup on an empty database, `DataInitializer` automatically seeds demo users, profiles, drives, Kanban applications, interview slots, mock assessments, offer letters, and portal content.

### 4. Run React Frontend
```bash
cd PAT
npm install
npm run dev
```
- Frontend runs on `http://localhost:5173` (with Vite proxy forwarding `/api`, `/applications`, `/drives`, `/students`, `/uploads` to `:8080`).
- For production builds, set `VITE_API_BASE_URL` to your deployed backend URL.

---

## Demo Test Credentials

| Role | Email | Password | Portal Route |
|------|-------|----------|--------------|
| **TPO / Placement Admin** | `tpo@pat.edu` | `Tpo@123` | `/tpo` |
| **Student** | `student@pat.edu` | `Student@123` | `/student` |
| **Recruiter / Company HR** | `hr@pat.edu` | `Hr@123` | `/hr` |
| **System Admin** | `admin@pat.edu` | `Admin@123` | `/admin` |
| **Coordinator** | `coordinator@pat.edu` | `Coord@123` | `/coordinator` |

---

## Core Modules Implemented
1. **Stateless JWT (Access + Refresh Tokens) & 3-Role RBAC:** Spring Security `@PreAuthorize` guards + React `Protected` routes + silent token refresh interceptor.
2. **Automated Eligibility Engine & Auto-Freeze Policy:** Real-time matching across CGPA, 10th/12th %, branches, active backlogs, gap years, graduation year, mandatory skills, and offer-tier upgrade locking (`REGULAR` / `DREAM` / `SUPER_DREAM` 2x CTC rule).
3. **Visual Hiring Pipeline Kanban:** 8-stage drag-and-drop board (`APPLIED → SHORTLISTED → TEST → TECH_1 → TECH_2 → HR → OFFER / REJECTED`) with MySQL audit logs and notifications.
4. **AI Resume ATS Analyzer:** Apache PDFBox text extraction + JD keyword & TF-IDF cosine scorer (with optional Gemini/OpenAI LLM enhancement).
5. **Smart Interview Slot Scheduler:** Self-booking with overlap/conflict detection and downloadable `.ics` calendar invites.
6. **Mock Assessment & Coding Arena:** Timed MCQ + Coding tests with instant auto-grading and TPO readiness leaderboard.
7. **Executive Analytics & NAAC/NBA Exports:** Live Recharts dashboards + one-click `.xlsx` (Apache POI), `.csv`, and `.pdf` (OpenPDF) downloads.
8. **Student Academic Verification & Digital Offer Vault:** Marksheet verification (`PENDING → VERIFIED / FLAGGED`) and digital offer issuance/acceptance.

---

## API Map

### Auth & Users (`/api/auth`, `/api/users`, `/api/admin`)
- `POST /api/auth/signup`, `POST /api/auth/verify-otp`, `POST /api/auth/resend-otp`
- `POST /api/auth/login`, `POST /api/auth/refresh`
- `POST /api/auth/forgot-password`, `POST /api/auth/reset-password`
- `GET /api/users/profile`, `POST /api/users/verify/{userId}`
- `GET /api/admin/stats`, `GET /api/admin/users`, `PUT /api/admin/users/{id}/toggle-active`, `DELETE /api/admin/users/{id}`
- `GET/POST /api/admin/maintenance`

### Drives, Eligibility & Applications (`/api/tpo`, `/applications`, `/api/pipeline`)
- `POST /api/tpo/drive`, `PUT /api/tpo/drive/{id}`, `PUT /api/tpo/drive/{id}/approve`, `PUT /api/tpo/drive/{id}/reject`, `DELETE /api/tpo/drive/{id}`
- `GET /api/tpo/drives/all`, `GET /api/tpo/drives/{userId}`
- `GET /applications/student/{studentId}/available`, `GET /applications/student/{studentId}/applied`
- `POST /applications`, `DELETE /applications/{id}`
- `GET /applications/eligibility`, `GET /applications/eligible-students/{driveId}`, `GET /applications/metrics`
- `GET /api/pipeline/board`, `PUT /api/pipeline/applications/{id}/stage`

### ATS, Interviews, Assessments, Analytics, Verification & Offers
- `POST /api/ats/analyze`, `POST /api/ats/analyze-profile`, `GET /api/ats/history`
- `POST /api/interviews/slots`, `GET /api/interviews/slots`, `GET /api/interviews/my-slots`, `POST /api/interviews/slots/{id}/book`, `POST /api/interviews/slots/{id}/cancel`, `GET /api/interviews/slots/{id}/ics`
- `GET /api/assessments`, `GET /api/assessments/{id}`, `POST /api/assessments`, `POST /api/assessments/{id}/submit`, `GET /api/assessments/my-submissions`, `GET /api/assessments/analytics`
- `GET /api/analytics/overview`, `GET /api/analytics/export/excel`, `GET /api/analytics/export/csv`, `GET /api/analytics/export/pdf`
- `GET /api/verification/students`, `PUT /api/verification/students/{userId}`
- `POST /api/offers`, `POST /api/offers/json`, `GET /api/offers`, `GET /api/offers/my`, `PUT /api/offers/{id}/respond`
- `GET /api/notifications`, `PUT /api/notifications/{id}/read`, `PUT /api/notifications/read-all`
