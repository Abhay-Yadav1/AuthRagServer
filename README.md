# AuthRagServer

AuthRagServer is a Spring Boot authentication and authorization service for RAG applications. It provides user registration, form-based login, OAuth 2.0/OpenID Connect endpoints, JWT access tokens, PKCE support for browser clients, and MySQL-backed user and role storage.

## Features

- User registration with input validation and BCrypt password hashing
- Email and role lookup through MyBatis
- Spring Security form login
- OAuth 2.0 Authorization Code flow
- PKCE support for the public SPA client
- OpenID Connect discovery and user-info support
- JWT access tokens with custom claims:
  - `user_id`
  - `full_name`
  - `roles`
- CORS configuration for a separate frontend
- Docker multi-stage build using Java 21

## Technology Stack

- Java 21
- Spring Boot 3.5.12
- Spring Authorization Server
- Spring Security
- Spring MVC
- MyBatis 3
- MySQL
- Maven
- Docker

## Project Structure

```text
src/main/java/com/example/ragauthserver
├── config/          Security, OAuth2 clients, CORS, JWT, and RSA configuration
├── controller/      Authentication and health endpoints
├── dto/             Registration request validation
├── mapper/          MyBatis mapper interface
├── model/           User and security principal models
└── service/         Spring Security UserDetailsService

src/main/resources
├── application.yaml Database and OAuth issuer configuration
└── mapper/          MyBatis SQL mappings
```

## Requirements

- Java 21
- Maven 3.9+ or the included Maven Wrapper
- MySQL 8+ (default port: `3307`)
- Docker, if running with containers

## Database Setup

The application does not create the database tables automatically. Create the database and tables before starting the server:

```sql
CREATE DATABASE IF NOT EXISTS auth_db;
USE auth_db;

CREATE TABLE users (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
);

CREATE TABLE user_roles (
    user_id BIGINT UNSIGNED NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (user_id, role_name),
    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES users (id)
        ON DELETE CASCADE
);
```

MySQL must be reachable at `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, and `MYSQL_PASSWORD`. The default development values are:

| Variable | Default |
|---|---|
| `MYSQL_HOST` | `localhost` |
| `MYSQL_PORT` | `3307` |
| `MYSQL_USER` | `root` |
| `MYSQL_PASSWORD` | `rootpassword` |

## Configuration

The application listens on port `9000` by default.

| Environment variable | Default | Purpose |
|---|---|---|
| `MYSQL_HOST` | `localhost` | MySQL host |
| `MYSQL_PORT` | `3307` | MySQL port |
| `MYSQL_USER` | `root` | MySQL username |
| `MYSQL_PASSWORD` | `rootpassword` | MySQL password |
| `AUTH_ISSUER_URI` | `http://localhost:9000` | Public authorization-server issuer URL |
| `FRONTEND_URL` | `http://localhost:5173` | SPA origin and OAuth redirect base URL |

Set public URLss to the externally reachable host and scheme when deploying behind Docker or a reverse proxy.

## Run Locally


Start MySQL on port `3307` and ensure the `auth_db` tables exist, then run:

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS/Linux:**

```bash
./mvnw spring-boot:run
```

The server starts at `http://localhost:9000`.

To override configuration:

```powershell
$env:MYSQL_HOST="localhost"
$env:MYSQL_PORT="3307"
$env:MYSQL_USER="root"
$env:MYSQL_PASSWORD="rootpassword"
$env:AUTH_ISSUER_URI="http://localhost:9000"
$env:FRONTEND_URL="http://localhost:5173"
.\mvnw.cmd spring-boot:run
```

## Run with Docker

Build the application image:

```bash
docker build -t auth-rag-server .
```

Start MySQL separately, create the database schema, and run the server:

```bash
docker run --rm -p 9000:9000 \
  -e MYSQL_HOST=host.docker.internal \
  -e MYSQL_PORT=3307 \
  -e MYSQL_USER=root \
  -e MYSQL_PASSWORD=rootpassword \
  -e AUTH_ISSUER_URI=http://localhost:9000 \
  -e FRONTEND_URL=http://localhost:5173 \
  auth-rag-server
```

On Linux, replace `host.docker.internal` with the reachable MySQL host or container network address.

## API

### Health

```http
GET /api/auth/health
```

Example:

```bash
curl http://localhost:9000/api/auth/health
```

Response:

```json
{
  "status": "ok",
  "service": "rag-auth-server"
}
```

### Register User

```http
POST /api/auth/register
Content-Type: application/json
```

Request body:

```json
{
  "email": "user@example.com",
  "fullName": "Example User",
  "password": "StrongPassword123"
}
```

Validation rules:

- `email`: required, valid email format
- `fullName`: required, 2–120 characters
- `password`: required, 8–72 characters

Example:

```bash
curl -X POST http://localhost:9000/api/auth/register \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"user@example.com\",\"fullName\":\"Example User\",\"password\":\"StrongPassword123\"}"
```

Success response (`201 Created`):

```json
{
  "userId": 1,
  "email": "user@example.com",
  "fullName": "Example User",
  "role": "ROLE_USER"
}
```

Duplicate email response (`409 Conflict`):

```json
{
  "error": "Email is already registered"
}
```

## OAuth 2.0 and OpenID Connect

The authorization server exposes standard Spring Authorization Server endpoints, including:

- `/oauth2/authorize`
- `/oauth2/token`
- `/oauth2/jwks`
- `/oauth2/userinfo`
- `/.well-known/openid-configuration`
- `/login`

### Registered Clients

| Client ID | Type | Flow | Notes |
|---|---|---|---|
| `rag-web-client` | Public SPA | Authorization Code + Refresh Token | PKCE required; redirect is `${FRONTEND_URL}/auth/callback` |
| `rag-dev-client` | Confidential | Authorization Code, Client Credentials | Client secret: `dev-client-secret`; intended for development/Postman only |

The SPA redirect URI is based on `FRONTEND_URL`. The development client uses `https://oauth.pstmn.io/v1/callback` for Postman testing.

OIDC scopes:

- `openid`
- `profile`

Application scopes:

- `rag.read`
- `rag.write`

Access tokens are valid for one hour. Refresh tokens for the web client are valid for seven days.

## JWT Claims

For access tokens issued to an authenticated user, the JWT includes:

```json
{
  "sub": "user@example.com",
  "user_id": 1,
  "full_name": "Example User",
  "roles": ["ROLE_USER"],
  "scope": ["openid", "profile", "rag.read"]
}
```

## Testing

Run the test suite:

**Windows:**

```powershell
.\mvnw.cmd test
```

**macOS/Linux:**

```bash
./mvnw test
```

Package the application:

```bash
./mvnw clean package
```

The packaged JAR is created under `target/`.

## Security Notes

- Passwords are never stored as plaintext.
- The SPA client uses a public client configuration with mandatory PKCE.
- The default development client secret is for local testing and should be replaced for any deployed environment.
- RSA keys are generated in memory on startup. Restarting the service invalidates existing JWTs and JWKS because the key changes.
- For production, persist and load a stable RSA key pair from a secret or key-management system.
- Use HTTPS and set `AUTH_ISSUER_URI` to the externally visible HTTPS issuer URL in deployed environments.
