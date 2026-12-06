# Vehicle Care Backend

Spring Boot REST API for the **Vehicle Maintenance Scheduling and Repair Tracking System**.
It is the production backend for the React + Vite frontend in `../frontend`.

- Java 21, Spring Boot 4, Maven
- Spring Web MVC and Spring Data JPA with Supabase PostgreSQL
- Cloudflare R2 image storage (S3-compatible)
- Spring Security with JWT (Bearer tokens) and BCrypt
- Jakarta Bean Validation
- Swagger / OpenAPI UI
- JUnit 5 + Mockito + MockMvc (H2-backed JPA tests)

---

## API contract

The frontend calls the API with a base URL that already includes `/api`
(for example `VITE_API_BASE_URL=http://localhost:8080/api`).

| Method | Path | Access | Description |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a customer, returns `{ token, user }` |
| POST | `/api/auth/login` | Public | Log in, returns `{ token, user }` |
| GET | `/api/ping` | Public | Render keep-awake health check (`alive`) |
| POST | `/api/upload` | Authenticated | Upload a multipart image to R2 and return its public URL |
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

The API uses Supabase PostgreSQL through Spring Data JPA. Hibernate updates the
schema on startup; configure the Supabase JDBC URL, username, and database password
in the environment.

The frontend currently uploads vehicle photos as base64 data URLs (up to **3 MB**,
enforced in the browser); these remain supported and are stored directly in the
`vehicles.image_url` column. For Cloudflare R2 object storage, send a multipart upload
to `POST /api/upload` and use the returned public URL. The backend validates base64
images as follows:

- the declared MIME type is `image/png`, `image/jpeg`, `image/jpg`, `image/webp`, or
  `image/gif`;
- the actual file signature matches the declared type;
- the decoded payload is a valid base64 image and is at most 3 MB.

Requests with a non-image payload or an oversized image return `400` with
`{ "message": "..." }`. Plain URLs (for example a CDN link) are also accepted and
passed through unchanged. For object storage, send a multipart request to
`POST /api/upload` with the `file` field; the response contains the public `url`
stored in the vehicle's `imageUrl`.

Cloudflare R2 is the configured object store. The authenticated endpoint
`POST /api/upload` accepts a multipart `file` field containing a PNG, JPEG, WebP,
or GIF image up to **3 MB**. The backend checks the file signature, uploads the
bytes directly to R2 under a generated object key, and returns
`{ "url": "https://pub-95947dc96fb947c49f7009ef07c24d4f.r2.dev/<object-key>" }`.
Set `R2_PUBLIC_URL` to that public base URL (or your bucket's public custom
domain). Invalid files return `400`; upload failures return a JSON error and do
not return a URL. Base64 data URLs already used by the frontend remain accepted
for compatibility when creating or updating vehicles.

---

## Configuration

Configuration is environment-driven; no production credentials are hardcoded.
The application imports an optional local `.env` file; on Render, supply the values
as service environment variables. `.env.example` lists the deployment database and
R2 variables.

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `SPRING_DATASOURCE_URL` | required | Supabase PostgreSQL JDBC URL (use the Supabase-provided connection details and require SSL) |
| `SPRING_DATASOURCE_USERNAME` | required | Supabase database username from the connection details |
| `SPRING_DATASOURCE_PASSWORD` | required | Supabase database password |
| `CLOUDFLARE_ACCOUNT_ID` | *(empty)* | Cloudflare account ID used to construct the R2 S3 endpoint |
| `R2_ACCESS_KEY_ID` | *(empty)* | R2 S3 access key ID |
| `R2_SECRET_ACCESS_KEY` | *(empty)* | R2 S3 secret access key |
| `R2_BUCKET_NAME` | *(empty)* | R2 bucket for uploaded images |
| `R2_PUBLIC_URL` | *(empty)* | Public base URL, e.g. `https://pub-95947dc96fb947c49f7009ef07c24d4f.r2.dev` |
| `JWT_SECRET` | development-only value | HMAC secret, **min 32 characters** |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24h) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed origins |
| `FRONTEND_URL` | *(empty)* | Deployed React app origin; added to global CORS allowlist |
| `ADMIN_EMAIL` | *(empty)* | Bootstrap admin email |
| `ADMIN_PASSWORD` | *(empty)* | Bootstrap admin password (min 8 chars) |
| `ADMIN_FULL_NAME` | `System Administrator` | Bootstrap admin name |
| `ADMIN_PHONE` | *(empty)* | Bootstrap admin phone |

The initial administrator is created on startup **only** when both
`ADMIN_EMAIL` and `ADMIN_PASSWORD` are set. Change the defaults before deploying.

### Supabase database connection

In your Supabase project's dashboard, open **Connect** and select the JDBC connection
details. Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and
`SPRING_DATASOURCE_PASSWORD` from those details, making sure the connection requires
SSL. If the direct database endpoint is not reachable from Render, use the Supabase
pooler connection details instead. Keep the URL, username, and password as separate
Render environment variables; do not commit database credentials.

---

## Running locally

Set the Supabase datasource variables to connect to the database. R2 uploads also need
`CLOUDFLARE_ACCOUNT_ID`, `R2_ACCESS_KEY_ID`, `R2_SECRET_ACCESS_KEY`, `R2_BUCKET_NAME`,
and `R2_PUBLIC_URL`; without them, image upload requests return a configuration error.

```bash
export JWT_SECRET='replace-with-a-random-secret-at-least-32-characters-long'
export ADMIN_EMAIL='admin@vehiclecare.local'
export ADMIN_PASSWORD='change_me_to_a_strong_password'

./mvnw spring-boot:run
```

For Render, deploy with the root `Dockerfile` and set the database/R2 variables from
`.env.example` in the service's Environment settings. Set `FRONTEND_URL` to the
Cloudflare Pages origin; the API also permits `http://localhost:5173`. The public
keep-awake endpoint is `GET /api/ping` and returns `alive`.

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

Tests use an in-memory H2 database with Spring Data JPA, so they do not contact Supabase
or Cloudflare. The suite covers:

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
├── entity        # Domain entities and enums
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

For deployment, set `VITE_API_BASE_URL` in the Cloudflare Pages build environment to
`https://<your-render-service>.onrender.com/api`. Set `FRONTEND_URL` in Render to the
exact Cloudflare Pages origin (for example, `https://your-app.pages.dev`) so the API
allows browser requests from the deployed frontend.
