# Customer Support Ticket System

A web application where customers raise support tickets, support agents manage and resolve them, and AI assists agents with categorization, summaries, and response suggestions.

Built with **Java 21 / Spring Boot** + **React / TypeScript**. The AI assist works with **no external API key**: transparent keyword scoring classifies category/priority, summaries are extractive, and suggested replies are category-aware templates an agent edits before sending. An optional LLM provider can be plugged in behind the same service interface (`AI_LLM_ENABLED`).

## Features

- **Auth & RBAC** — JWT (BCrypt passwords), roles `CUSTOMER` / `AGENT` / `ADMIN`. Public registration creates customers only; customers see only their own tickets and never internal notes or audit trails.
- **Tickets** — create, search/filter (status, priority, category, assignee, text), assign to agents, status workflow (`OPEN → IN_PROGRESS → WAITING_ON_CUSTOMER → RESOLVED → CLOSED`), comments + internal notes.
- **SLA** — due time set from priority (URGENT 4h, HIGH 8h, MEDIUM 24h, LOW 72h), breach flag in API and UI, stats endpoint.
- **AI assist** — auto category + priority with confidence on create, AI summary, suggested reply, and a preview endpoint `POST /api/ai/classify`.
- **Audit trail** — every create/update/comment recorded with actor and change detail.
- **Frontend** — React + TypeScript dashboard (shadcn-style tokens), demo mode with sample data, live AI classification preview while typing, stats, filters, ticket detail with AI panel.

## Architecture

```
frontend/  React + TypeScript + Vite (demo mode by default)
backend/   Spring Boot 3.4, Java 21
  domain/      Ticket, AppUser, TicketComment, AuditEvent, enums
  repository/  Spring Data JPA (search query with optional filters)
  service/     TicketService (workflow, RBAC visibility, audit), AiAssistService, SlaPolicy
  security/    JWT filter + Spring Security, method-level @PreAuthorize
  web/         AuthController, TicketController, DTO records
PostgreSQL     via Docker Compose
```

Design choices: one service layer owns workflow rules so controllers stay thin; AI is a plain service with no vendor lock-in; DTO records keep entities out of the API; `open-in-view` is off.

## Run it

### Everything with Docker

```bash
cp .env.example .env
docker compose up --build
```

- Frontend (demo mode): http://localhost:5173
- API + Swagger: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

### Backend only (needs PostgreSQL)

```bash
cd backend
DATABASE_URL=jdbc:postgresql://localhost:5432/tickets DB_USERNAME=tickets DB_PASSWORD=tickets mvn spring-boot:run
```

### Frontend only (demo mode, no backend needed)

```bash
cd frontend
npm install
npm run dev
```

Set `VITE_DEMO_MODE=false` and `VITE_API_BASE_URL=http://localhost:8080` to point the UI at the API.

## Demo accounts (seeded once, disable with `SEED_ENABLED=false`)

| Role | Email | Password |
| --- | --- | --- |
| Admin | admin@demo.local | Admin123! |
| Agent | agent@demo.local | Agent123! |
| Customer | customer@demo.local | Customer123! |

## API

| Method | Path | Who | Purpose |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | public | Register as customer, returns JWT |
| POST | `/api/auth/login` | public | Login, returns JWT |
| POST | `/api/tickets` | any role | Create ticket (AI auto-classifies) |
| GET | `/api/tickets?status=&priority=&category=&assigneeId=&q=` | any role | Search/filter (customers: own only) |
| GET | `/api/tickets/{id}` | owner/agent/admin | Ticket + comments + audit |
| PATCH | `/api/tickets/{id}` | agent/admin | Status, priority, category, assignee |
| POST | `/api/tickets/{id}/comments` | owner/agent/admin | Comment or internal note |
| GET | `/api/tickets/stats` | any role | Total/open/resolved/SLA-breached counts |
| GET | `/api/agents` | agent/admin | Assignable agents |
| POST | `/api/ai/classify` | any role | Preview category/priority/summary/reply |

## Tests

```bash
cd backend && mvn test        # JUnit/Mockito + MockMvc auth flow (H2)
cd frontend && npm test       # Vitest: classification, filters, SLA, UI
cd frontend && npm run build  # type-check + production build
```

## Environment

See `.env.example`. Never commit a real `JWT_SECRET`; the default is for local demo only.
