# Vehicle Care Backend

Spring Boot REST API for the **Vehicle Maintenance Scheduling and Repair Tracking System**.
It is the production backend for the React + Vite frontend in `../frontend`.

- Java 21, Spring Boot 4, Maven
- Spring Web MVC, Spring Data JPA / Hibernate
- PostgreSQL
- Spring Security with JWT (Bearer tokens) and BCrypt
- Jakarta Bean Validation
- Swagger / OpenAPI UI
- JUnit 5 + Mockito + MockMvc (H2 in PostgreSQL mode for tests)

---

## API contract

The frontend calls the API with a base URL that already includes `/api`
(for example `VITE_API_BASE_URL=http://localhost:8080/api`).

| Method | Path | Access | Description |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a customer, returns `{ token, user }` |
| POST | `/api/auth/login` | Public | Log in, returns `{ token, user }` |
| GET | `/api/admin/users` | Admin | List all accounts |
| PUT | `/api/users/{id}` | Owner / Admin | Update `fullName`, `phone`, `address` |
| PUT | `/api/users/{id}/password` | Owner / Admin | Change password |
| GET | `/api/vehicles?customerId={id}` | Owner / Admin | List vehicles |
| POST | `/api/vehicles` | Owner / Admin | Add vehicle |
| PUT | `/api/vehicles/{id}` | Owner / Admin | Update vehicle |
| DELETE | `/api/vehicles/{id}` | Owner / Admin | Delete vehicle (`204`) |
| GET | `/api/services` | Public | List services (customers see active only) |
| POST | `/api/services` | Admin | Create service |
| PUT | `/api/services/{id}` | Admin | Update service |
| DELETE | `/api/services/{id}` | Admin | Delete service (`204`) |
| GET | `/api/appointments?customerId={id}` | Owner / Admin | List appointments |
| POST | `/api/appointments` | Owner / Admin | Book appointment (status `PENDING`) |
| PATCH | `/api/appointments/{id}/status` | Admin | Approve / reject appointment |
| GET | `/api/repairs?appointmentIds={id1,id2}` | Owner / Admin | List repairs |
| POST | `/api/repairs` | Admin | Ensure a repair exists for an appointment |
| PUT | `/api/repairs/{id}` | Admin | Update repair stage / details |
| GET | `/api/maintenance-records?customerId={id}` | Owner / Admin | List maintenance history |
| POST | `/api/maintenance-records` | Admin | Create maintenance record |
| PUT | `/api/maintenance-records/{id}` | Admin | Update maintenance record |
| DELETE | `/api/maintenance-records/{id}` | Admin | Delete maintenance record (`204`) |
| GET | `/api/activities` | Authenticated | Activities for current user (all for admin) |
| POST | `/api/activities` | Authenticated | Log an activity |

Responses use the exact field names from the frontend contract
(`frontend/src/services/types.ts`). IDs are serialized as strings, dates as ISO
strings, money as numbers (`BigDecimal`), and `year` / `mileage` /
`durationMinutes` as integers. For vehicles, `registrationNumber`, `make`, and
`model` are required; `year`, `color`, `fuelType`, `mileage`, `imageUrl`, and
`retrievalLocation` are nullable and are returned as `null` when unset. Every user
has an `avatarColor`. Passwords are never exposed. Successful DELETE requests
return `204 No Content`. Errors use `{ "message": "..." }`.

Interactive documentation is available at:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

---

## Business rules enforced by the API

- Registration always creates a `CUSTOMER`; only the bootstrap process creates admins.
- Customers can only book services for vehicles they own.
- New appointments start as `PENDING` with a unique reference (e.g. `VC-2026-1234`).
- Only admins can approve or reject appointments.
- Approving an appointment automatically creates a repair record in the
  `APPOINTMENT_CONFIRMED` stage.
- Moving a repair to `COMPLETED` sets the related appointment to `COMPLETED` and
  creates exactly one maintenance record for that appointment reference
  (re-completing does not duplicate it).
- Every significant action is written to the activity log.
- Duplicate registration (email) and duplicate vehicle registration numbers are rejected.
- Ownership checks prevent ID tampering: a customer cannot read or modify another
  customer's profile, vehicles, appointments, repairs, or records.

---

## Optional vehicle fields and images

Only `registrationNumber`, `make`, and `model` are required. `year`, `color`,
`fuelType`, `mileage`, `imageUrl`, and `retrievalLocation` accept `null`; create
persists `null` exactly as supplied and never invents defaults such as the current
year, `Petrol`, or `0` mileage. On update, omitted optional fields keep their stored
value, while an explicit `null` (or a blank string for text fields) clears it.
Responses always include the optional fields, returning `null` when unset.

Existing installations are migrated in place on startup. The migration only drops
obsolete `NOT NULL` constraints and converts legacy empty image/location strings to
`null`; it does not delete or rewrite any other vehicle data.

The frontend uploads vehicle photos as base64 data URLs (up to **3 MB**, enforced in
the browser). This project does **not** include external file/object storage, so the
data URL is validated and stored directly in the `vehicles.image_url` column. The
backend validates:

- the declared MIME type is `image/png`, `image/jpeg`, `image/jpg`, `image/webp`, or
  `image/gif`;
- the actual file signature matches the declared type;
- the decoded payload is a valid base64 image and is at most 3 MB.

Requests with a non-image payload or an oversized image return `400` with
`{ "message": "..." }`. Plain URLs (for example a CDN link) are also accepted and
passed through unchanged.

> **Production note:** storing multi-megabyte base64 strings in PostgreSQL is
> convenient for local development but not ideal at scale. For production, upload
> images to object storage (S3, Azure Blob, Cloudinary, etc.), store the resulting
> HTTPS URL in `imageUrl`, and keep the same request/response shape. The column is
> sized to accommodate current base64 uploads; object storage avoids the extra
> database size and read cost.

---

## Configuration

Configuration is environment-driven; no production credentials are hardcoded.
Spring Boot does **not** read a `.env` file automatically, so supply these as real
environment variables (shell `export`, an IntelliJ run configuration, or your hosting
platform). `.env.example` is only a reference template showing the available keys.

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/vehicle_care` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | Database user |
| `DB_PASSWORD` | `12345` | Database password (local dev default — override in production) |
| `JPA_DDL_AUTO` | `update` | Hibernate schema strategy |
| `JWT_SECRET` | development-only value | HMAC secret, **min 32 characters** |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24h) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed origins |
| `ADMIN_EMAIL` | *(empty)* | Bootstrap admin email |
| `ADMIN_PASSWORD` | *(empty)* | Bootstrap admin password (min 8 chars) |
| `ADMIN_FULL_NAME` | `System Administrator` | Bootstrap admin name |
| `ADMIN_PHONE` | *(empty)* | Bootstrap admin phone |

The initial administrator is created on startup **only** when both
`ADMIN_EMAIL` and `ADMIN_PASSWORD` are set. Change the defaults before deploying.

---

## Running locally

Prerequisite: a running PostgreSQL database. Create the database first:

```bash
createdb vehicle_care
# or: psql -c "CREATE DATABASE vehicle_care;"
```

Then start the API:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/vehicle_care
export DB_USERNAME=postgres
export DB_PASSWORD=12345
export JWT_SECRET='replace-with-a-random-secret-at-least-32-characters-long'
export ADMIN_EMAIL='admin@vehiclecare.local'
export ADMIN_PASSWORD='change_me_to_a_strong_password'

./mvnw spring-boot:run
```

Build a runnable jar:

```bash
./mvnw clean package
java -jar target/vehicle-care-backend-1.0.0.jar
```

---

## Tests

```bash
./mvnw test
```

Tests use an in-memory H2 database in PostgreSQL compatibility mode
(`src/test/resources/application-test.properties`), so they do not require a
PostgreSQL server. The suite covers:

- Registration, login, duplicate email, and password not being serialized
- Vehicle CRUD and duplicate registration numbers
- Required-only vehicle creation with null optionals, null clearing on update, and
  required-field validation
- Optional vehicle retrieval location and base64 image type/size validation
- Cross-customer access being blocked
- Appointment booking → admin approval → repair creation → completion →
  maintenance record creation, with no duplicates on re-completion
- Customers being unable to change appointment status
- Unit tests for `AuthService`

---

## Project structure

```
src/main/java/com/vehiclecare
├── config        # OpenAPI, admin bootstrap
├── controller    # REST endpoints
├── dto           # Request/response records
├── entity        # JPA entities and enums
├── exception     # Domain exceptions + global handler
├── mapper        # Entity → DTO mapping
├── repository    # Spring Data JPA repositories
├── security      # JWT filter/service, security config, current-user helpers
└── service       # Business logic and ownership checks
```

---

## Connecting the frontend

In `../frontend`, create `.env`:

```bash
VITE_API_BASE_URL=http://localhost:8080/api
```

Start the frontend (`npm run dev`) and it will use this API instead of the mock
implementation. CORS is preconfigured for `http://localhost:5173`.
