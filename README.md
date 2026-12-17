# yugo-auth

Authentication, user accounts, organizations and KYC verification for the Yugo transit platform.

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.5.0](https://img.shields.io/badge/Spring_Boot-3.5.0-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?logo=jsonwebtokens&logoColor=white)
![Cloudflare R2](https://img.shields.io/badge/Cloudflare_R2-F38020?logo=cloudflare&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-green)](LICENSE)

[Yugo overview](https://github.com/yugo-org) · [Architecture](https://github.com/yugo-org#architecture) · [Run the platform](https://github.com/yugo-org/yugo-infra)

## What it does

Issues the JWTs that [yugo-gateway](https://github.com/yugo-org/yugo-gateway) validates, and owns users, fleet organizations and document verification. Other Yugo services call it to look up users. Shared types come from [yugo-commons](https://github.com/yugo-org/yugo-commons).

```mermaid
flowchart LR
    G[yugo-gateway] --> A[yugo-auth :8081]
    S[trip, routing, analytics] --> A
    A --> P[(PostgreSQL)]
    A --> R[(Redis)]
    A --> F[(Cloudflare R2 / S3)]
    A -.OTP, testing channel.-> D[Discord webhook]
    A -->|register| E[yugo-eureka]
```

## Features

- Phone and password login; access token (15 min) plus a rotating refresh token in an HTTP-only cookie (7 days)
- Logout and token blacklisting in Redis; revocation feed for conductor devices
- OTP send, verify and password reset. There is no SMS or email provider: codes go to a Discord webhook if set, otherwise to the log at DEBUG level only
- Roles for passengers, admins, operators and organization staff; organizations and membership
- Document upload to S3-compatible storage with admin review; concession fares only after approval

## Tech stack

Java 21, Spring Boot 3.5.0 (Web, Security, Data JPA, Data Redis), PostgreSQL, Redis, JJWT 0.12.6, AWS S3 SDK, Eureka client.

## Getting started

Prerequisites: JDK 21, PostgreSQL with a `yugo_auth` schema, Redis, an S3-compatible bucket, and [yugo-commons](https://github.com/yugo-org/yugo-commons) installed (`./mvnw install` in that repo).

| Variable | Description |
|---|---|
| `DB_URL` | JDBC URL (default points at host `yugo-postgres`, database `yugodb`) |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials |
| `REDIS_HOST`, `REDIS_PORT` | Redis (default `yugo-redis:6379`) |
| `JWT_SECRET` | Base64-encoded signing key, same as the gateway |
| `INTERNAL_SECRET` | Internal API secret (`internal.api.secret`) |
| `S3_BUCKET_NAME`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_REGION`, `S3_ENDPOINT` | Document storage |
| `OTP_DISCORD_WEBHOOK` | Optional OTP delivery webhook for testing |
| `COOKIE_DOMAIN`, `COOKIE_SECURE`, `COOKIE_SAME_SITE`, `COOKIE_PATH` | Refresh cookie settings; set `COOKIE_SECURE=false` for plain HTTP |
| `EUREKA_HOST` | Eureka hostname (default `yugo-eureka`) |
| `EUREKA_USER` | Eureka basic-auth user |
| `EUREKA_PASSWORD` | Eureka basic-auth password (match the Eureka server) |

```bash
./mvnw spring-boot:run
```

Runs on port 8081, with Swagger UI at `/docs`. Hibernate creates and updates tables on startup (`ddl-auto=update`); the SQL files in `db/migration` are not run automatically.

Docker (run from the directory that contains both `yugo-commons` and `yugo-auth`):

```bash
docker build -f yugo-auth/Dockerfile -t yugo-auth .
```

The image exposes port 8081.

## API

All paths are under `/api/v1`.

| Method | Path | Description |
|---|---|---|
| POST | `/auth/register`, `/auth/login` | Create account, sign in |
| POST | `/auth/refresh`, `/auth/logout` | Refresh or end a session |
| GET | `/auth/me` | Current user |
| POST | `/auth/otp/send`, `/auth/otp/verify`, `/auth/otp/resend` | One-time passwords |
| POST | `/auth/password/reset-request`, `/auth/password/reset` | Forgotten password |
| GET | `/auth/revocations?since=` | Revocations for offline devices |
| GET | `/users`, `/users/{userId}` | List (admin) and fetch users |
| PATCH | `/users/{userId}`, `/users/{userId}/role`, `/active`, `/password` | Update profile; admin actions |
| DELETE | `/users/{userId}` | Delete user (admin) |
| POST, GET | `/organizations`, `/organizations/{orgId}`, `/organizations/{orgId}/members` | Organizations and members |
| DELETE | `/organizations/{orgId}/members/{userId}` | Remove member |
| POST | `/operators` | Create operator (admin) |
| POST | `/documents/upload` | Upload a KYC document |
| POST | `/verification/request` | Submit for verification |
| GET | `/verification/request/{requestId}`, `/verification/user/{userId}`, `/verification/requests` | View requests |
| POST | `/verification/{requestId}/review` | Approve or reject (admin) |

## Project layout

```
src/main/java/com/yugo/auth/
  config/ controller/ dto/ entity/ exception/
  repository/ security/ service/ spec/
src/main/resources/db/migration/   schema SQL
```

## Part of Yugo

Yugo is a smart public transit platform for Kathmandu: NFC/QR fare payment and live bus tracking. See all repositories at https://github.com/yugo-org.

## License

[MIT](LICENSE)
