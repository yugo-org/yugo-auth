
# 🚀 yugo-auth

`yugo-auth` is the **authentication and authorization microservice** of the **Yugo Smart Mobility Platform**. It manages user registration, login, OTP verification, secure JWT-based sessions, role-based access, document verification, and integrations with Cloudflare R2, Twilio, PostgreSQL, and Redis.

---

## 📚 Table of Contents

- [✅ Features](#-features)
- [🛠️ Tech Stack](#️-tech-stack)
- [🚀 Getting Started](#-getting-started)
  - [⚙️ Prerequisites](#️-prerequisites)
  - [📁 Environment Variables](#-environment-variables)
  - [📦 Running Locally](#-running-locally)
  - [🐳 Running with Docker Compose](#-running-with-docker-compose)
- [🧪 Testing](#-testing)
- [🌐 API Endpoints](#-api-endpoints)
- [📂 Project Structure](#-project-structure)
- [🧑‍💻 Development Notes](#-development-notes)
- [📄 License](#-license)
- [📬 Contact](#-contact)

---

## ✅ Features

- 🔐 JWT-based login & refresh token via HTTP-only cookies
- 📱 Phone/email OTP for verification and password reset
- 🧾 Document upload & admin verification (Cloudflare R2-backed)
- 🔄 Token blacklisting with Redis
- 👮 Role-based (ADMIN/OPERATOR/PASSENGER) and type-based (REGULAR/STUDENT/...) access control
- 📤 Email & SMS integration (SendGrid / Twilio)
- ⚙️ Docker + GitHub Actions for CI/CD
- 🧪 H2 in-memory DB profile for testing

---

## 🛠️ Tech Stack

- **Java 21**
- **Spring Boot 3.5+**
- **PostgreSQL**
- **Redis**
- **JWT (JJWT 0.12.6)**
- **Cloudflare R2 (S3-compatible SDK)**
- **Docker & Docker Compose**
- **JUnit 5 + Mockito**
- **GitHub Actions**

---

## 🚀 Getting Started

### ⚙️ Prerequisites

- Java 23
- Maven
- Docker & Docker Compose

### 📁 Environment Variables

Create a `.env` file based on `.env.example` with the following keys:

```env
DB_URL=jdbc:postgresql://localhost:5432/yugo_auth
DB_USERNAME=postgres
DB_PASSWORD=your_db_pass

REDIS_HOST=localhost
REDIS_PORT=6379

JWT_SECRET=your_jwt_secret_key

S3_BUCKET_NAME=yugo-files
S3_ACCESS_KEY=your_r2_access
S3_SECRET_KEY=your_r2_secret
S3_REGION=auto
S3_ENDPOINT=https://<account_id>.r2.cloudflarestorage.com

MAIL_HOST=smtp.yourprovider.com
MAIL_USERNAME=your@mail.com
MAIL_PASSWORD=your_mail_password

TWILIO_ACCOUNT_SID=...
TWILIO_AUTH_TOKEN=...
TWILIO_PHONE_NUMBER=+1...
````

> You can also pass these as Docker secrets or GitHub Actions secrets in production.

---

### 📦 Running Locally

1. Start dependencies:

   ```bash
   docker-compose up -d auth-db auth-redis
   ```

2. Run app:

   ```bash
   ./mvnw spring-boot:run
   ```

3. App runs on:
   `http://localhost:8081`

---

### 🐳 Running with Docker Compose

To run the service in containerized mode:

```bash
docker-compose up --build
```

Access: `http://localhost:8081`

> Default port is `8081`. You can change it in `application.yml`.

---

## 🧪 Testing

Run tests:

```bash
./mvnw test
```

Test profile uses:

* H2 in-memory DB
* Mock Redis
* Mock mail/SMS sender

Test reports generated at `target/surefire-reports/`.

---

## 🌐 API Endpoints

All endpoints are prefixed with `/api/auth`.

### 🔐 Auth

| Method | Endpoint         | Description         |
| ------ | ---------------- | ------------------- |
| POST   | `/login`         | Login via phone     |
| POST   | `/register`      | Register a new user |
| POST   | `/logout`        | Invalidate session  |
| POST   | `/token/refresh` | Refresh JWT         |
| GET    | `/status`        | Health check        |

**Example login request**:

```json
{
  "phone": "9800000000",
  "password": "secure123"
}
```

### 🔄 OTP (Phone/Email)

| Method | Endpoint      | Description |
| ------ |---------------| ----------- |
| POST   | `/otp/send`   | Send OTP    |
| POST   | `/otp/verify` | Verify OTP  |

```json
{
  "identifier": "9800000000",
  "otp": "123456",
  "type": "PHONE"
}
```

### 📤 Document

| Method | Endpoint            | Description           |
| ------ | ------------------- | --------------------- |
| POST   | `/documents/upload` | Upload user document  |
| POST   | `/documents/verify` | Admin verify document |

> Upload uses `multipart/form-data`.

---

## 📂 Project Structure

```
project/
└── yugo-auth/
    ├── config/         # Configuration (security, mail, etc.)
    ├── controller/     # REST API endpoints
    ├── dto/            # Data transfer objects
    ├── entity/         # JPA entities
    ├── exception/      # Global error handling
    ├── repository/     # JPA Repositories
    ├── security/       # JWT filters, user details
    ├── service/        # Business logic
    └── YugoAuthApplication.java
```

---

## 🧑‍💻 Development Notes

* OTPs are stored in Redis with rate limiting.
* JWTs are stateless, refresh token revocation via Redis.
* Cloudflare R2 is used for document storage (via S3-compatible SDK).
* Uses GitHub Actions (`.github/workflows/ci.yml`) to:

    * Run tests
    * Build Docker image
    * Push to DockerHub (`subashdhami/yugo-auth`)

---

## 📄 License

Licensed under the [MIT License](./LICENSE).

---

## 📬 Contact

For contributions, issues, or feature requests:

* GitHub Issues: [yugo-auth/issues](https://github.com/yugo-org/yugo-auth/issues)
* Email: `subashdhamee@gmail.com`

```
