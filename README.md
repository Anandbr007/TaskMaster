# TaskMaster – collaborative task tracking backend

A REST API for creating, assigning and tracking tasks inside teams, with comments, file attachments and
real-time notifications.

**Stack:** Java 21 · Spring Boot 3.3 · Spring Security + JWT · Spring Data JPA (Hibernate) · SQLite · Maven

## Features

| Area | What it does |
|------|--------------|
| Auth | Register, log in (username *or* email), log out (token revocation), BCrypt password hashing, JWT (HS256) |
| Profile | View/update profile, change password |
| Tasks | CRUD, status (`OPEN`, `IN_PROGRESS`, `COMPLETED`), priority, due date, overdue flag |
| Query | Filter (status, priority, team, assignee, due range), full-text-style search on title/description, sort, pagination |
| Teams | Create team, invite by username/email, join with invite code, leave/remove member |
| Collaboration | Assign tasks to team members, comments, file attachments |
| Notifications | Persisted notifications + live push over Server-Sent Events (SSE) |

## Getting started

Requirements: **JDK 21** and **Maven 3.9+**.

```bash
mvn clean package         # build
mvn spring-boot:run       # start on http://localhost:8080
```

The SQLite database file (`taskmaster.db`) and `uploads/` folder are created in the working directory on first run.

### Configuration (environment variables)

| Variable | Default | Purpose |
|----------|---------|---------|
| `JWT_SECRET` | dev-only value | HMAC signing key, **min. 32 bytes. Set a strong value in any real deployment.** |
| `TASKMASTER_DB` | `taskmaster.db` | SQLite file path |
| `TASKMASTER_UPLOADS` | `uploads` | Directory for attachments |

Other settings (token lifetime, max upload size, port) are in `src/main/resources/application.yml`.

## Quick tour with curl

```bash
# 1. register (returns a token) and log in
curl -s -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","email":"alice@example.com","password":"Passw0rd!x","fullName":"Alice"}'
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"identifier":"alice","password":"Passw0rd!x"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])')
AUTH="Authorization: Bearer $TOKEN"

# 2. create a task
curl -s -X POST localhost:8080/api/tasks -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"title":"Write report","description":"Q4 numbers","dueDate":"2030-01-31","priority":"HIGH"}'

# 3. list / filter / search / sort
curl -s "localhost:8080/api/tasks?status=OPEN&q=report&sortBy=dueDate&direction=asc" -H "$AUTH"

# 4. mark completed
curl -s -X POST localhost:8080/api/tasks/1/complete -H "$AUTH"

# 5. live notifications (SSE)
curl -N "localhost:8080/api/notifications/stream" -H "$AUTH"
```

## API reference

All endpoints except register/login require `Authorization: Bearer <token>`. Errors share one JSON shape:
`{timestamp, status, error, message, path, fieldErrors?}`.

### Auth & profile
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Create account → `201` + token |
| POST | `/api/auth/login` | `{identifier, password}` → token |
| POST | `/api/auth/logout` | Revoke the current token → `204` |
| GET | `/api/users/me` | View profile |
| PUT | `/api/users/me` | Update `fullName` / `email` |
| PUT | `/api/users/me/password` | `{currentPassword, newPassword}` |

### Tasks
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/tasks` | Create (`title`, `description`, `dueDate`, `priority`, optional `teamId`, `assigneeId`) |
| GET | `/api/tasks` | List with filters: `status`, `priority`, `teamId`, `assigneeId`, `assignedToMe`, `q`, `dueBefore`, `dueAfter`; sort: `sortBy` (`createdAt`, `updatedAt`, `dueDate`, `title`, `status`, `priority`), `direction`; paging: `page`, `size` |
| GET | `/api/tasks/assigned-to-me` | Tasks assigned to the caller |
| GET/PUT/DELETE | `/api/tasks/{id}` | Read / replace editable fields / delete |
| PATCH | `/api/tasks/{id}/status` | `{status}` |
| POST | `/api/tasks/{id}/complete` | Shortcut for status `COMPLETED` |
| PATCH | `/api/tasks/{id}/assignee` | `{assigneeId}` (`null` unassigns) |

### Teams
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/teams` | Create team (caller becomes owner) |
| GET | `/api/teams` | Teams I belong to |
| GET | `/api/teams/{id}` | Team details (invite code visible to owner only) |
| POST | `/api/teams/{id}/members` | Owner invites `{identifier}` (username or email) |
| POST | `/api/teams/join` | Join with `{inviteCode}` |
| DELETE | `/api/teams/{id}/members/{userId}` | Owner removes a member, or a member leaves |

### Comments & attachments
| Method | Path | Description |
|--------|------|-------------|
| POST/GET | `/api/tasks/{id}/comments` | Add / list comments |
| POST | `/api/tasks/{id}/attachments` | `multipart/form-data`, field `file` (max 10 MB) |
| GET | `/api/tasks/{id}/attachments` | List attachment metadata |
| GET | `/api/attachments/{id}/download` | Download |
| DELETE | `/api/attachments/{id}` | Uploader or task owner only |

### Notifications
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/notifications/stream` | SSE stream, events named `notification` (browsers: `new EventSource('/api/notifications/stream?token=<jwt>')`) |
| GET | `/api/notifications` | History (`unreadOnly`, `page`, `size`) |
| POST | `/api/notifications/{id}/read`, `/read-all` | Mark as read |

Notification types: `TASK_ASSIGNED`, `TASK_UPDATED`, `TASK_COMPLETED`, `COMMENT_ADDED`, `ATTACHMENT_ADDED`,
`TEAM_INVITE`, `TEAM_JOINED`.

## Design notes

* **Layering:** `controller` (HTTP only) → `service` (rules, transactions) → `repository` (Spring Data). DTO records
  keep entities out of the API. One `GlobalExceptionHandler` produces consistent errors.
* **Access control:** a task is visible to its creator, its assignee and all members of its team (`TaskAccess`).
  Anything else returns `404`, so task IDs cannot be probed. Only the creator or team owner can delete a task.
* **Assignment rule:** you can assign a task to yourself, or to another user only if the task belongs to a team and
  that user is a member.
* **Security:** BCrypt hashes; stateless JWT with a `jti`; logout stores the `jti` in a revocation table; login errors
  don't reveal whether the account exists; sort fields are whitelisted; `LIKE` wildcards in search are escaped;
  uploads are stored under random names and always served as downloads; the SSE endpoint is the only one that accepts
  `?token=` (needed by `EventSource`).
* **Notifications:** saved in the same transaction as the change and pushed over SSE only after commit.
* **SQLite:** the connection pool is limited to one connection (SQLite has a single writer). To move to PostgreSQL,
  swap the driver/dialect in `pom.xml` and `application.yml`; no code changes are needed.
* **Schema:** generated by Hibernate (`ddl-auto: update`) for simplicity; use Flyway/Liquibase for production.

## Project layout

```
src/main/java/com/taskmaster
├── config/       security + typed properties
├── controller/   REST endpoints
├── dto/          request/response records
├── exception/    ApiException + global handler
├── model/        JPA entities
├── repository/   Spring Data repositories
├── security/     JWT service + request filter
└── service/      business logic, SSE hub, specifications
```
