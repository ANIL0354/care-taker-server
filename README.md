# CareRide

Spring Boot 3.2.x / Java 17 backend for caretakers who book patient transport to and from hospitals.

## Features

- `POST /api/auth/signup` — registers a `CARETAKER` (role is never accepted from the request)
- `POST /api/auth/login` — returns a signed JWT
- `POST /api/auth/forgot-password` — emails a one-time password if the account exists (always returns a generic message)
- `POST /api/auth/reset-password` — validates the OTP and sets a new password
- `GET /api/hospitals` — lists hospitals
- `GET /api/slots?date=yyyy-MM-dd` — lists future pickup slots with remaining capacity
- `GET /api/bookings` — lists the authenticated caretaker's bookings with statuses, newest first
- `POST /api/payments/orders` — reserves slots, creates a `PENDING_PAYMENT` booking, and returns a Razorpay order
- `POST /api/payments/verify` — verifies the Razorpay signature and marks the booking and rides `CONFIRMED`
- `POST /api/payments/{bookingId}/cancel` — cancels a pending booking and releases the reserved slots
- `POST /api/payments/webhook` — public Razorpay webhook that reconciles captured or failed payments

Each ride costs ₹800 per 2-hour slot. Slots are held while checkout is open and are released if payment is abandoned for `RAZORPAY_PENDING_TTL_MINUTES` (default 20 minutes). No reschedule, driver app, tracking, or notifications.

## Slot generation

Slots are 2-hour windows starting at 06:00, 08:00, 10:00, 12:00, 14:00 and 16:00 (ending at 18:00), each with capacity 3. A `SlotGenerationJob` keeps the next `SLOT_GENERATION_DAYS_AHEAD` days (default 5, including today) populated with these predefined windows. It runs once on startup and then daily at `SLOT_GENERATION_CRON` (default 00:05). Generation is idempotent: existing `slot_start` values are skipped.

## Prerequisites

- JDK 17
- Maven (or the included `./mvnw` wrapper)
- PostgreSQL database (the Neon pooled connection is configured by default)
- Docker with Compose (optional)

## Environment variables

| Variable | Required | Example |
|---|---|---|
| `JWT_SECRET` | production yes, dev optional | `openssl rand -base64 48` (must decode to at least 32 bytes) |
| `JWT_EXPIRATION_MS` | no | `3600000` |
| `DB_URL` | no | Neon JDBC URL without `user` or `password` parameters |
| `DB_USERNAME` | no | `neondb_owner` |
| `DB_PASSWORD` | yes | set it in your shell, never in source control |
| `RAZORPAY_KEY_ID` | yes (payments) | `rzp_test_xxxxxxxxxxxx` from the Razorpay dashboard |
| `RAZORPAY_KEY_SECRET` | yes (payments) | Razorpay key secret, never commit it |
| `RAZORPAY_WEBHOOK_SECRET` | yes (webhooks) | secret configured on the webhook endpoint |
| `RAZORPAY_CURRENCY` | no | `INR` |
| `RAZORPAY_COMPANY_NAME` | no | `CareRide` |
| `RAZORPAY_PENDING_TTL_MINUTES` | no | `20` |
| `MAIL_HOST` | yes (password reset) | `smtp.gmail.com` |
| `MAIL_PORT` | no | `587` |
| `MAIL_USERNAME` | yes (password reset) | SMTP username / sender address |
| `MAIL_PASSWORD` | yes (password reset) | SMTP password or app password |
| `MAIL_FROM` | no | defaults to `MAIL_USERNAME` |
| `PASSWORD_RESET_OTP_LENGTH` | no | `6` |
| `PASSWORD_RESET_OTP_EXPIRY_MINUTES` | no | `10` |
| `PASSWORD_RESET_MAX_ATTEMPTS` | no | `5` |
| `SLOT_GENERATION_DAYS_AHEAD` | no | `5` (today through the next 4 days) |
| `SLOT_GENERATION_CAPACITY` | no | `3` |
| `SLOT_GENERATION_CRON` | no | `0 5 0 * * *` (daily at 00:05) |

When `MAIL_HOST`/`MAIL_FROM` are not set, the app still runs; the password reset OTP is written to the server log instead of being emailed (handy for local development).

If `JWT_SECRET` is not set, the app logs a warning and uses an ephemeral key: it starts, but tokens stop working after a restart. Always set it in production. In IntelliJ, add `JWT_SECRET` under Run → Edit Configurations → Environment variables.

Set the database credentials through `DB_USERNAME` / `DB_PASSWORD`; do not put `user=` or `password=` in `DB_URL`.

## Run locally

```bash
export JWT_SECRET=$(openssl rand -base64 48)
read -s -p "Neon DB password: " DB_PASSWORD; export DB_PASSWORD

./mvnw spring-boot:run
```

Or build and run the jar:

```bash
./mvnw clean package
java -jar target/care-ride-0.0.1-SNAPSHOT.jar
```

Flyway applies `V1__init.sql` and `V2__seed.sql`: three hospitals, one admin
(`admin@careride.com` / `Admin@123`). `V3` adds Tricity hospitals; `V4` replaces
future 30-minute slots with 2-hour slots from 06:00 to 20:00 for the next 14 days
with capacity 3; `V5` adds patient latitude/longitude and the ₹800-per-2-hour-ride
fare to bookings; `V6` adds the complete house address; `V7` adds the payment statuses
and the `payments` table; `V8` adds the `password_reset_otps` table. Hibernate uses `ddl-auto: validate`.
The migrations are PostgreSQL-specific; if the target database already has a
Flyway history from MySQL, use a fresh database or repair that history.

## Health check

`GET http://localhost:8080/actuator/health` is public and reports app/database status.
`GET http://localhost:8080/actuator/info` is public and reports basic app info.

## API docs

Swagger UI: `http://localhost:8080/swagger-ui/index.html`
OpenAPI JSON: `http://localhost:8080/v3/api-docs`
Public endpoints include auth, actuator health/info, and Swagger. For protected APIs, click **Authorize** and enter `Bearer <jwt-token>`.

## Run with Docker Compose

```bash
export JWT_SECRET=$(openssl rand -base64 48)
read -s -p "Neon DB password: " DB_PASSWORD; export DB_PASSWORD
./mvnw clean package
docker compose up --build
```

Compose starts the app on port `8080` and connects it to the configured Neon database.

## API examples

```bash
BASE=http://localhost:8080

# 1. Signup
curl -s -X POST "$BASE/api/auth/signup" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Rahul Verma","email":"rahul@example.com","phone":"9876543210","password":"Password@123"}'

# 2. Login
TOKEN=$(curl -s -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"email":"rahul@example.com","password":"Password@123"}' | jq -r .token)

# 3. List hospitals
curl -s "$BASE/api/hospitals" -H "Authorization: Bearer $TOKEN"

# 4. List available slots for tomorrow
DATE=$(date -v+1d +%F)
curl -s "$BASE/api/slots?date=$DATE" -H "Authorization: Bearer $TOKEN"

# 5. List my previous bookings
curl -s "$BASE/api/bookings" -H "Authorization: Bearer $TOKEN"

# 6. Create a Razorpay order (reserves the slot and returns bookingId/orderId)
curl -s -X POST "$BASE/api/payments/orders" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"hospitalId":1,"patientName":"Asha Verma","patientPhone":"9876543211","homeAddress":"Sector 12, Chandigarh","houseAddress":"House 245, Block C","patientLatitude":30.7415,"patientLongitude":76.7685,"mobilityNeed":"WALKING","notes":"","rides":[{"direction":"HOME_TO_HOSPITAL","slotId":10}]}'

# 7. After Razorpay Checkout returns, verify the payment and confirm the booking
curl -s -X POST "$BASE/api/payments/verify" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"bookingId":100,"razorpayOrderId":"order_REPLACE_ME","razorpayPaymentId":"pay_REPLACE_ME","razorpaySignature":"REPLACE_ME"}'
```

Also see `api-requests.http`.

## Payments (Razorpay)

1. The app calls `POST /api/payments/orders` with the booking body. The backend validates the slots, increments `booked_count`, creates a `PENDING_PAYMENT` booking and rides, then creates a Razorpay order for `totalFare * 100` paise. The response contains `bookingId`, `razorpayOrderId`, `razorpayKeyId`, `amount`, and `currency`.
2. The app opens Razorpay Checkout with those values (native WebView on device, checkout.js on web).
3. On success, the app calls `POST /api/payments/verify` with the Razorpay IDs and signature. The backend verifies `HMAC_SHA256(order_id|payment_id)` using `RAZORPAY_KEY_SECRET`, marks the payment `PAID`, and confirms the booking.
4. Configure a Razorpay webhook to `POST /api/payments/webhook` for `payment.captured`, `payment.failed`, and `order.paid`. The endpoint is public but validates the `X-Razorpay-Signature` header using `RAZORPAY_WEBHOOK_SECRET`.
5. If checkout is dismissed, the app calls `POST /api/payments/{bookingId}/cancel`. A scheduled job also releases abandoned `PENDING_PAYMENT` bookings after `RAZORPAY_PENDING_TTL_MINUTES`.

Use test-mode keys (`rzp_test_...`) during development. The key secret and webhook secret stay on the server; the app only receives the publishable `razorpayKeyId`.

## Tests

```bash
./mvnw test
```

Unit tests use Mockito; the signup/login integration test uses in-memory H2 with Flyway disabled.
