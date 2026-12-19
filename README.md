# StageGate | FSD-41 backend

Multi-Level Review and Sign-Off System: a submitter submits an item, an assigned Level 1 reviewer makes a decision, and only a Level 1 approval unlocks the assigned Level 2 reviewer. Level 2 approval is the final sign-off. Rejection terminates the workflow.

## Stack
Java 21 · Spring Boot 3.5.7 · Spring MVC · Spring Data MongoDB · Spring Security · JWT · BCrypt · Maven · OpenAPI · Docker

## Roles
| Role | Permissions |
|---|---|
| SUBMITTER | Register, authenticate, create/edit/delete own drafts, submit, view own progress and history. |
| REVIEWER_LEVEL_1 | See own assigned queue and previously reviewed submissions; approve or reject assigned Level 1 review. |
| REVIEWER_LEVEL_2 | See only assigned or previously reviewed submissions; approve/reject assigned Level 2 after preceding approval. |

Registration always creates SUBMITTER; no public API can promote a user. Reviewer accounts are provisioned from environment variables. The stored stage configuration supplies review order and required role; each submission snapshots its definition. A pure policy function validates the complete prefix of prior approvals, active stage, assignment, role, finality, and separation of duties. The server is authoritative.

## API
All protected routes require a signed JWT (HttpOnly session cookie or Authorization Bearer). Non-GET requests also use the CSRF token from GET /api/auth/csrf, supplied as X-XSRF-TOKEN. Fetch with cookies. The API returns a JSON success/data envelope or a structured error with status/code/message.

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/health | API and MongoDB connectivity |
| GET | /api/auth/csrf | CSRF token |
| POST | /api/auth/register | Register submitter |
| POST | /api/auth/login | Authenticate and set JWT cookie |
| GET | /api/auth/me | Current user |
| POST | /api/auth/logout | Revoke session |
| GET | /api/workflow | Ordered workflow definition |
| GET | /api/dashboard | Role-scoped counts |
| GET | /api/submissions | Search, filter, sort and paginate visible submissions |
| POST | /api/submissions | Create draft (title, description, referenceUrl) |
| GET | /api/submissions/{id} | Details and allowedActions |
| PUT | /api/submissions/{id} | Update draft (fields and version) |
| POST | /api/submissions/{id}/submit | Submit draft (version) |
| POST | /api/submissions/{id}/review | Decision (stageId, decision APPROVE or REJECT, remarks, version) |
| GET | /api/submissions/{id}/history | Review/activity history |
| DELETE | /api/submissions/{id}?version=0 | Soft-delete own draft (actual version required) |

Errors include 400 invalid input, 401 unauthenticated, 403 forbidden, 404 missing, 409 review order/finality/concurrency conflicts. Swagger: http://localhost:8080/swagger-ui/index.html.

## MongoDB schema
| Collection | Main fields |
|---|---|
| users | id, unique normalized email, name, passwordHash, role, active, createdAt, lastLoginAt |
| workflow_config | id, name, ordered stages (id, label, reviewerRole) |
| submissions | id, unique submissionNo, version, title, description, referenceUrl, workflowId, status, owner, assignee, stages, stageIndex, timestamps, reviews[], history[], deleted |
| audit_logs | id, action, actorId, actorName, requestId, details, at |
| counters | id, seq |
| revoked_tokens | id (JWT identifier), expiresAt (TTL index) |

The submission's status, review decisions and activity history are written together in an optimistic-locking single-document update. With replica-set transactions enabled, accompanying audit writes are atomic with workflow data. On standalone local MongoDB, the separate audit/counter operations are not one transaction (the core submission update remains atomic).

## Run
See START_HERE.md in the archive, or ensure Java 21, Maven, and MongoDB are installed and running. From the backend directory:

```bash
export JWT_SECRET="$(openssl rand -base64 48)"
export DEMO_ENABLED=true
export DEMO_PASSWORD='StageGateLocal@2026'
mvn clean test
mvn spring-boot:run
```

For the live API test run `python3 scripts/verify_api.py` with the same DEMO_PASSWORD. Test suite uses three seeded users. It checks protected routes, strict review order, duplicate decisions, rejection, history and logout.

## Deploy
1. Create your own MongoDB Atlas cluster, database user with limited access to the required database, and appropriate network access for your hosting provider. Put the actual MongoDB connection URI in a private host environment variable, not in Git.
2. Push this directory as its own GitHub repository. Create a Render Web Service from that repository, choosing the Docker runtime. Set health check path `/api/health`.
3. Set private environment variables: MONGODB_URI, a fresh randomly generated Base64 JWT_SECRET (48 bytes recommended), COOKIE_SECURE=true, MONGODB_TRANSACTIONS=true (for Atlas replica set). Set DEMO_ENABLED=false and configure BOOTSTRAP_REVIEWER1_EMAIL/PASSWORD and BOOTSTRAP_REVIEWER2_EMAIL/PASSWORD; register a submitter on the frontend. Alternatively enable demo seeding privately for assessment with a unique DEMO_PASSWORD and share it only through an approved channel. Do not expose demo credentials in public GitHub.
4. Confirm the deployed health endpoint returns database CONNECTED. Use actual backend URL in frontend rewrite config. Provider settings may differ; verify in the dashboard.
5. Update both README files with actual live deployment links, then run the live API tests against the deployed environment if demo accounts are enabled.

## Verification
22 dependency-free policy checks passed. Java syntax parsed successfully (26 source/test files). Maven dependency build, live MongoDB test and deployment are pending verification in an environment with dependencies and database available. Deployment is not claimed.

## Links
- Backend repository: pending creation
- Frontend repository: pending creation
- Backend live URL: pending deployment
- Frontend live URL: pending deployment

## Live Application

- Frontend: https://stage-gate-fsd-41.vercel.app
- Backend: https://stagegate-fsd41-backend.onrender.com
- API Health: https://stagegate-fsd41-backend.onrender.com/api/health
- GitHub: https://github.com/tejaswinachiyar/StageGate-FSD41

## Frontend

React 19, Vite, responsive CSS and REST API integration.

To run locally:
1. Open the frontend directory.
2. Run npm install.
3. Run npm run dev.

## Faculty Evaluation

| Role | Demo Account |
|---|---|
| Submitter | asha@stagegate.test |
| Level 1 Reviewer | ravi@stagegate.test |
| Level 2 Reviewer | meena@stagegate.test |

Demo passwords are shared privately with faculty.

New users can register as Submitters.

## Deployment Architecture

Vercel (React) → Render (Spring Boot) → MongoDB Atlas

Both frontend and backend are maintained in this repository.

Note: The free backend may take a minute or longer to start after inactivity.
