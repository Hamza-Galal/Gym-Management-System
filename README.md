# Gym Management System

A REST API for running a gym: members, trainers, membership plans, session booking, training records and workout prescriptions.

## Features

- JWT authentication with three roles: `ADMIN`, `TRAINER` and `MEMBER`
- Member self-registration, profile management, deactivation and reactivation
- Trainer management with specializations and weekly availability
- Membership plans and purchases, with no overlapping memberships
- Session booking with conflict checks and available time slots
- Training records and workout prescriptions for completed sessions
- Search, pagination and sorting

## Tech Stack

- Java 21
- Spring Boot 4.1.3 (Web MVC, Data JPA, Security, Validation)
- PostgreSQL with Flyway migrations
- JJWT 0.12.6
- Lombok, spring-dotenv
- Maven, JUnit, Testcontainers

## Getting Started

### Prerequisites

- JDK 21
- PostgreSQL running on `localhost:5432`
- Docker (for tests that use Testcontainers)

### 1. Create the database

```sql
CREATE DATABASE gym_management_system;
```

Flyway creates the tables when the application starts.

### 2. Create a `.env` file in the project root

```properties
DB_USERNAME=postgres
DB_PASSWORD=your_database_password
JWT_SECRET=your_base64_secret
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=your_admin_password
```

- `JWT_SECRET` must be Base64 and at least 32 bytes when decoded. You can generate one with `openssl rand -base64 32`.
- `ADMIN_PASSWORD` must be 8 to 72 bytes.
- The admin account is created on first startup.
- Never commit this file.

### 3. Run the application

```bash
./mvnw spring-boot:run        # macOS / Linux
mvnw.cmd spring-boot:run      # Windows
```

The API runs at `http://localhost:8088`.

## Configuration

| Property | Default | Description |
|---|---|---|
| `server.port` | `8088` | HTTP port |
| `jwt.expiration` | `86400000` | Token lifetime in ms (24 hours) |
| `gym.session.duration-minutes` | `60` | Required session length |
| `gym.session.cancellation-window-hours` | `2` | Latest a member can cancel before a session |
| `gym.pagination.default-size` | `10` | Default page size |
| `gym.pagination.max-size` | `100` | Maximum page size |

CORS allows requests from `http://localhost:5173`.

## Authentication

Log in to get a token:

```http
POST /api/auth/login
Content-Type: application/json

{ "email": "admin@example.com", "password": "your_admin_password" }
```

Send it with protected requests:

```http
Authorization: Bearer <token>
```

Only login and member registration are public.

## API Endpoints

"Owner" means the user the data belongs to.

### Auth and members

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/login` | Public |
| GET | `/api/auth/me` | Authenticated |
| POST | `/api/members` | Public |
| GET | `/api/members` | Admin |
| GET | `/api/members/me` | Member |
| GET, PUT, DELETE | `/api/members/{id}` | Admin, owner |
| PATCH | `/api/members/{id}/reactivate` | Admin |

### Trainers, specializations and availability

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/trainers` | Authenticated |
| GET | `/api/trainers/{id}` | Authenticated |
| POST | `/api/trainers` | Admin |
| PUT, DELETE | `/api/trainers/{id}` | Admin |
| PATCH | `/api/trainers/{id}` (reactivate) | Admin |
| PUT | `/api/trainers/{id}/specialization` | Admin |
| GET | `/api/specialization` | Authenticated |
| GET | `/api/specialization/{id}` | Authenticated |
| GET | `/api/specialization/{id}/trainers` | Authenticated |
| POST | `/api/specialization` | Admin |
| DELETE | `/api/specialization/{id}` | Admin |
| GET | `/api/trainers/{trainerId}/availability?day=MONDAY` | Authenticated |
| POST | `/api/trainers/{trainerId}/availability` | Admin |
| DELETE | `/api/trainers/{trainerId}/availability/{availabilityId}` | Admin |
| GET | `/api/trainers/{trainerId}/available-slots?date=yyyy-MM-dd` | Authenticated |

### Membership plans and memberships

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/membership-plans` | Authenticated |
| GET | `/api/membership-plans/{id}` | Authenticated |
| POST | `/api/membership-plans` | Admin |
| PATCH | `/api/membership-plans/{id}/archive` | Admin |
| GET, POST | `/api/members/{memberId}/memberships` | Admin, owner |

### Sessions

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/sessions` | Admin, member |
| GET | `/api/sessions` | Admin |
| GET | `/api/sessions/{id}` | Admin, session member, session trainer |
| GET | `/api/members/{memberId}/sessions` | Admin, owner |
| GET | `/api/trainers/{trainerId}/sessions` | Admin, owner |
| PATCH | `/api/sessions/{id}/confirm` | Admin, session trainer |
| PATCH | `/api/sessions/{id}/cancel` | Admin, session member |
| PATCH | `/api/sessions/{id}/complete` | Session trainer |
| PATCH | `/api/sessions/{id}/no-show` | Session trainer |

### Training records and prescriptions

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/sessions/{sessionId}/training-record` | Admin, session trainer |
| GET | `/api/training-records/{id}` | Admin, session member, session trainer |
| GET | `/api/members/{memberId}/training-records` | Admin, owner, trainer (own sessions only) |
| POST | `/api/training-records/{recordId}/prescriptions` | Admin, session trainer |
| GET | `/api/training-records/{recordId}/prescriptions` | Admin, session member, session trainer |
| GET | `/api/members/{memberId}/prescriptions` | Admin, owner, trainer (own sessions only) |

## Search, Pagination and Sorting

| Endpoint | Filters | Sort fields |
|---|---|---|
| `/api/members` | `name` | `name`, `email`, `createdAt` |
| `/api/trainers` | `name`, `specialization` | `name`, `experience`, `sessionFee` |
| `/api/sessions` | `status`, `startDate`, `endDate` | `startTime`, `createdAt`, `status` |

Example: `GET /api/trainers?name=omar&page=0&size=10&sort=experience,desc`

## Business Rules

### Booking

- The member and trainer must both be active.
- The member needs a membership covering the session date.
- The session must be in the future and inside the trainer's working hours.
- Neither the member nor the trainer can have an overlapping session.

Example request (admins must also send `memberId`):

```json
{
  "trainerId": 1,
  "startTime": "2027-01-11T10:00",
  "endTime": "2027-01-11T11:00"
}
```

### Session status

```text
SCHEDULED -> CONFIRMED -> COMPLETED
    |            |------> NO_SHOW
    |            |
    +------------+------> CANCELLED
```

A session can be marked completed or no-show only after its start time.

### Other rules

- Phone numbers must be Egyptian mobile numbers and are stored as `+20...`.
- A member or trainer with upcoming sessions cannot be deactivated.
- A specialization in use by a trainer cannot be deleted.
- A session can have only one training record.

## Error Format

```json
{
  "timeStamp": "2026-12-24T10:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Trainer already has a session at that time",
  "path": "/api/sessions"
}
```

Validation errors also include a `fieldError` object.

## Testing

```bash
./mvnw test
```

Tests that use Testcontainers need Docker running. Tests without it connect to your local database.

## Project Structure

```text
src/main/java/com/gym/GymManagementSystem/
├── Config/        # Security and admin setup
├── Controller/    # REST endpoints
├── DTO/           # Request and response objects
├── Exception/     # Custom exceptions and global handler
├── Model/         # Entities and enums
├── Pagination/    # Paging, search and sorting
├── Repository/    # Data access
├── Security/      # JWT filter and service
└── Service/       # Business logic
```

## 🔗 Project Links

- **GitHub Repository (Frontend):** [Gym Management System](https://github.com/Balance312/GYM-Website)

## 👥 Team Members

- **Hamza Ahmed:** [LinkedIn Profile](https://www.linkedin.com/in/hamza-ahmed-3a531a372/)
- **Abdullah Sherif:** [LinkedIn Profile](https://www.linkedin.com/in/abdullah-sherif-28b337333/)