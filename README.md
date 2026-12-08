# Smart Parking Management System (SPMS): Backend and System Controller

SWE7302 Advanced Software Development, Assessment 2. This is the code deliverable for the
**Backend and System Controller** role (team Member 3). The scenario, Northbridge City Council,
and every tariff and demo account are **hypothetical**.

## What this code contains

| Area | Classes | Report section |
|---|---|---|
| **Singleton**: central coordinator | `service/ParkingSystem` (Spring singleton-scoped facade) | 8.1 |
| **Factory**: spot creation | `model/spot/ParkingSpotFactory`, `SpotSpecification` | 8.2 |
| **Observer**: notifications and audit | `event/*`, `ObserverDispatcher` (after commit), `event/observer/*` | 8.3 |
| **Strategy**: pricing | `pricing/PricingStrategy` and its Hourly, FlatRate and EVPremium implementations, `PricingService` (context) | 8.4 |
| MVC controllers (the system controller) | `controller/*`: Reservation, Payment, Search, Attendant, Admin, Auth, Notification | 5 |
| Domain model (OOP) | `model/*`: abstract `User` and `ParkingSpot` hierarchies, `Reservation` state machine | 6, 7 |
| Prevention of double booking | `ParkingSpotRepository.findByIdForUpdate`, overlap query, `db/postgres/constraints.sql` | 6.4 |
| Security | `config/SecurityConfig`, `security/*`, `exception/GlobalExceptionHandler` | 9 |
| Time-based rules | `service/ReservationExpiryScheduler` | 8.3 |
| Browser front end (MVC views) | `web/*` controllers, `templates/*.html` (Thymeleaf), `static/css/spms.css` | 5 |

The application has two ways in, and both go through the same `ParkingSystem` facade and services:

- **Web pages** at http://localhost:8080: search, book, pay with a sandbox test card, view, cancel,
  check in and out, notifications, an attendant dashboard and an admin revenue and audit page.
  They use form login with a session cookie and CSRF protection.
- **JSON API** under `/api/**`, using stateless HTTP Basic authentication.

## Requirements

- JDK 21 or newer. The code targets Java 21 and was tested on JDK 27.
- Apache Maven 3.9 or newer.
- PostgreSQL 15 or newer, only for the optional `postgres` profile.

## Build, test and run

```bash
mvn clean test                 # 65 unit and integration tests (H2 in-memory database)
mvn spring-boot:run            # open http://localhost:8080 in a browser (demo data loaded)
```

To use PostgreSQL instead of H2:

```bash
export SPMS_DB_PASSWORD=...    # never commit credentials
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
psql -d spms -f src/main/resources/db/postgres/constraints.sql   # once, after the first start
```

## Demo accounts (local testing only)

All five demo accounts use the password `spms-demo-password-2026`. It is set by `spms.demo.password`
in `application.properties`. Disable demo data (`spms.demo-data.enabled=false`) outside development.

| E-mail | Role | Notes |
|---|---|---|
| `driver@spms.test` | DRIVER | petrol car, no Blue Badge |
| `ev.driver@spms.test` | DRIVER | electric vehicle, so may book EV bays |
| `badge.driver@spms.test` | DRIVER | Blue Badge holder, so may book accessible bays |
| `attendant@spms.test` | ATTENDANT | occupancy dashboard and spot status |
| `admin@spms.test` | ADMIN | lots, spots, tariffs, reports and audit log |

## Example API calls

```bash
P=spms-demo-password-2026
curl "localhost:8080/api/search?spotType=STANDARD&start=2026-12-20T10:00:00Z&end=2026-12-20T12:30:00Z"
curl -u driver@spms.test:$P -H 'Content-Type: application/json' \
     -d '{"spotId":8,"start":"2026-12-20T10:00:00Z","end":"2026-12-20T12:30:00Z"}' localhost:8080/api/reservations
curl -u driver@spms.test:$P -H 'Content-Type: application/json' \
     -d '{"paymentToken":"tok_visa","idempotencyKey":"demo-payment-0001"}' localhost:8080/api/reservations/1/payments
curl -u driver@spms.test:$P localhost:8080/api/notifications
curl -u attendant@spms.test:$P localhost:8080/api/attendant/occupancy
```

Use the payment token `tok_declined` to simulate a declined card. The response is HTTP 402 and the
booking stays PENDING. The sandbox gateway never moves money.

## Main endpoints

| Method and path | Role | Purpose |
|---|---|---|
| `POST /api/auth/register` | public | register a driver (password of at least 15 characters) |
| `GET /api/lots`, `GET /api/search` | public | car parks and priced availability |
| `POST /api/reservations` | DRIVER | create a PENDING booking (409 if taken, 422 if not eligible) |
| `POST /api/reservations/{id}/payments` | DRIVER | pay (201 captured / 402 declined, idempotent) |
| `POST /api/reservations/{id}/cancel`, `/check-in` and `/check-out` | DRIVER | lifecycle |
| `GET /api/attendant/occupancy`, `PATCH /api/attendant/spots/{id}/status` | ATTENDANT | monitoring |
| `POST /api/admin/lots`, `.../spots`, `.../policies`, `GET /api/admin/reports/revenue` | ADMIN | administration |

## Test evidence and known limitations

[docs/test-evidence.txt](docs/test-evidence.txt) has the recorded test results and a manual API run.

Known limitations:

- The tests run on H2. The PostgreSQL exclusion constraint (concurrency layer 3) has not yet been
  run against a real PostgreSQL server.
- Notifications are stored in the app only. E-mail and SMS are not implemented.
- An event can be lost if the server stops between commit and dispatch (a transactional outbox
  is future work).
- Account lockout after failed logins is designed but not implemented.
- The demo data is loaded just after the web server starts, so a request in the first second can
  see empty lists.
