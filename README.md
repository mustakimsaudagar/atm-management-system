# ATM Management System

A REST API built with Java 17+, Spring Boot, Spring Security, JWT, Spring Data JPA, and MySQL 8.

## Requirements

- JDK 17 or later
- Maven 3.8+
- MySQL 8

Create the `atm_management` MySQL database or allow the configured JDBC URL to create it. The local defaults use username `root` and password `root`; override these with `DB_USERNAME` and `DB_PASSWORD` for your installation.

Before starting the application, configure a private Base64 JWT key of at least 32 bytes. In PowerShell:

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

The service refuses to start without `JWT_SECRET`. Tokens expire after 15 minutes by default; set `JWT_EXPIRATION_MS` to change this.

To provision the initial administrator, set both `ATM_ADMIN_USERNAME` and `ATM_ADMIN_PASSWORD` before starting. The password must have at least 12 characters. It is BCrypt-hashed before storage. No default administrator credentials are created.

## Run and Test

```powershell
mvn test
mvn spring-boot:run
```

Flyway applies versioned schema changes from `src/main/resources/db/migration`. Hibernate validates the mappings and does not create or alter the production schema. Tests use an isolated in-memory H2 database.

## API

Swagger UI: `http://localhost:8080/swagger-ui.html`

| Method | Endpoint | Access |
| --- | --- | --- |
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| POST | `/api/admin/login` | Public |
| GET | `/api/customer/profile` | CUSTOMER |
| GET | `/api/customer/balance` | CUSTOMER |
| PUT | `/api/customer/change-pin` | CUSTOMER |
| POST | `/api/atm/withdraw` | CUSTOMER |
| POST | `/api/atm/deposit` | CUSTOMER |
| POST | `/api/atm/transfer` | CUSTOMER |
| GET | `/api/atm/transactions` | CUSTOMER |
| GET | `/api/admin/customers` | ADMIN |
| GET | `/api/admin/customers/{accountId}` | ADMIN |
| GET | `/api/admin/transactions` | ADMIN |
| GET | `/api/admin/summary` | ADMIN |
| PUT | `/api/admin/accounts/{accountId}/block` | ADMIN |
| PUT | `/api/admin/accounts/{accountId}/activate` | ADMIN |

Send the login `accessToken` as `Authorization: Bearer <token>` on protected requests. Transaction history accepts optional `type`, `from`, and `to` (`YYYY-MM-DD`), plus `page` and `size` (maximum 100). Withdrawal limits are configurable with `ATM_WITHDRAWAL_MAX` and `ATM_WITHDRAWAL_DAILY_LIMIT`.

All amounts use `BigDecimal` with a maximum of two fractional digits. PINs and administrator passwords are BCrypt hashes, and financial changes are transactional and use pessimistic account locks.

## Layers

- `controller`: REST routes and request validation
- `service`: account, authentication, ATM, and admin business rules
- `repository`: persistence and account-locking queries
- `entity`: JPA customer, account, admin, and transaction models
- `dto`: API request and response types
- `config`: security, OpenAPI, and opt-in admin provisioning
- `security`: JWT and principal loading
- `exception`: consistent REST error bodies