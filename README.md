# Airbnb Clone — Hotel Booking Backend

A hotel-booking REST API built with **Java 21, Spring Boot 4.1, PostgreSQL, and Stripe**. Guests can search hotels, reserve rooms, complete payments through Stripe Checkout, and cancel confirmed bookings. Hotel managers can manage hotels, rooms, daily inventory, and booking reports.

This project explores backend engineering challenges such as **concurrent inventory updates, temporary room reservations, payment-webhook processing, and dynamic pricing**.

> **Backend only:** There is no frontend. Explore and test the API through Swagger UI or Postman.

## Features

### Guests
- Sign up and log in with JWT access tokens and a refresh-token cookie
- Search hotels by city and date range, with paginated average nightly prices
- View hotel details and room prices
- Reserve rooms, add guests, and start Stripe Checkout
- Cancel confirmed bookings and request a Stripe refund
- Manage profiles and saved guests, and view personal bookings

### Hotel Managers
- Create, update, activate, and delete hotels
- Manage rooms; activating a hotel generates one year of daily inventory per room
- View and update daily inventory, close dates, and adjust surge factors
- View bookings for their hotels and revenue reports

### Dynamic Pricing
- Recompute prices hourly with composable pricing strategies

## Tech Stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Security | Spring Security, JWT (JJWT), BCrypt |
| Payments | Stripe Checkout, webhooks, refunds |
| Mapping / Boilerplate | ModelMapper, Lombok |
| API Documentation | springdoc OpenAPI / Swagger UI |
| Build | Maven |

## Architecture

The application is a **layered monolith**:

`Controller → Service (interface + implementation) → Repository`

DTOs form the API boundary, while global exception handling and a response wrapper provide consistent API responses.

```text
com.devendra.project1.AirBnb
├── controller   REST endpoints for auth, hotels, bookings, admin, and webhooks
├── service      business logic for bookings, checkout, inventory, and pricing
├── strategy     composable pricing strategies
├── repository   Spring Data JPA repositories and locking queries
├── entity       JPA entities and enums
├── security     JWT filter, JWT service, auth service, and security config
├── dto / advice request and response models, global exception handling
└── config       Stripe and ModelMapper configuration
```

### Data Model

```mermaid
erDiagram
    APP_USER ||--o{ HOTEL : owns
    APP_USER ||--o{ BOOKING : makes
    APP_USER ||--o{ GUEST : saves
    HOTEL ||--o{ ROOM : has
    HOTEL ||--o{ INVENTORY : has
    HOTEL ||--o{ HOTEL_MIN_PRICE : "daily lowest price"
    ROOM ||--o{ INVENTORY : "one row per day"
    ROOM ||--o{ BOOKING : "booked as"
    HOTEL ||--o{ BOOKING : receives
    BOOKING }o--o{ GUEST : "booking_guest"

    INVENTORY {
        Long id PK
        Long hotel_id FK
        Long room_id FK
        LocalDate date
        int total_count
        int booked_count
        int reserved_count
        BigDecimal surge_factor
        BigDecimal price
        boolean closed
    }

    BOOKING {
        Long id PK
        Long hotel_id FK
        Long room_id FK
        Long user_id FK
        int rooms_count
        LocalDate check_in_date
        LocalDate check_out_date
        BigDecimal amount
        string booking_status
        string payment_session_id
    }
```

The `INVENTORY` table has a unique constraint on `(hotel_id, room_id, date)`.

### Booking and Payment Flow

```mermaid
sequenceDiagram
    actor Guest
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant Stripe

    Guest->>API: POST /bookings/init
    API->>DB: Lock matching inventory rows
    API->>DB: Reserve rooms and set booking to RESERVED
    Guest->>API: POST /bookings/{id}/addGuests
    API->>DB: Set booking to GUESTS_ADDED
    Guest->>API: POST /bookings/{id}/payments
    API->>Stripe: Create Checkout Session
    API->>DB: Set booking to PAYMENT_PENDING
    API-->>Guest: Return Checkout URL
    Guest->>Stripe: Complete payment
    Stripe->>API: checkout.session.completed webhook
    API->>API: Verify signature and check for duplicate confirmation
    API->>DB: Set booking to CONFIRMED
    API->>DB: Move reserved_count to booked_count
```

### Booking States

```mermaid
stateDiagram-v2
    [*] --> RESERVED
    RESERVED --> GUESTS_ADDED
    GUESTS_ADDED --> PAYMENT_PENDING
    PAYMENT_PENDING --> CONFIRMED : Stripe webhook
    CONFIRMED --> CANCELLED : cancellation flow
```

## Key Design Decisions

### 1. One Inventory Row Per Room Per Day

Inventory is pre-generated for a year when a hotel is activated. Availability is calculated as:

`total_count - booked_count - reserved_count`

A stay uses a **half-open date range**: check-in is included and check-out is excluded. For example, a stay from December 1 to December 3 occupies the nights of December 1 and 2.

### 2. Pessimistic Locking for Inventory Updates

Booking initialization locks matching inventory rows with `PESSIMISTIC_WRITE`. This serializes competing transactions for the same inventory rows and helps prevent overbooking when availability checks and updates run within the appropriate transaction.

### 3. Reservation Before Payment Confirmation

`reserved_count` tracks rooms held during checkout, while `booked_count` tracks confirmed bookings. The payment webhook moves inventory from reserved to booked after Stripe confirms payment.

### 4. Signed, Idempotent Payment Webhook

The webhook verifies Stripe's signature before processing the event. It also checks whether a booking is already confirmed to avoid confirming the same booking twice.

### 5. Cancellation and Refunds

Cancellation locks and releases matching booked inventory rows and verifies the number of rows updated. The service then requests a Stripe refund.

**Important:** The database transaction and Stripe are separate systems. A database rollback cannot undo a refund that Stripe has already completed. Reliable handling of failures between these systems requires additional retry, idempotency, or reconciliation logic.

### 6. Dynamic Pricing Strategies

Pricing rules are composed so they can be added or reordered without changing the other strategies.

| Strategy | Rule |
|---|---|
| Base | Room base price |
| Surge | Multiplied by the day's `surge_factor` |
| Occupancy | ×1.2 when more than 80% of rooms are booked |
| Urgency | ×1.15 for dates within the next 7 days |
| Holiday | Multiplier from a holiday lookup |

### 7. Denormalized Minimum-Price Table

The hourly pricing job stores the lowest daily price per hotel in `hotel_min_price`, allowing hotel search to query precomputed price data instead of calculating it from all inventory rows.

### 8. Monetary Values

Amounts are represented with `BigDecimal`. Stripe amounts are sent in the smallest currency unit for the configured currency (for example, paise for INR and cents for USD).

## API Overview

Base URL: `http://localhost:8080/api/v1`

| Area | Method and Path | Description |
|---|---|---|
| Auth | `POST /auth/signup` | Register a user |
| Auth | `POST /auth/login` | Log in; returns an access token and sets a refresh-token cookie |
| Auth | `POST /auth/refresh` | Refresh the access token |
| Browse | `GET /hotels/search` | Search hotels by city and dates |
| Browse | `GET /hotels/{hotelId}/info` | Hotel details and rooms |
| Booking | `POST /bookings/init` | Initialize a room reservation |
| Booking | `POST /bookings/{id}/addGuests` | Attach guests |
| Booking | `POST /bookings/{id}/payments` | Create a Stripe Checkout session |
| Booking | `POST /bookings/{id}/cancel` | Cancel a confirmed booking and request a refund |
| Booking | `POST /bookings/{id}/status` | Get booking status |
| User | `GET/PATCH /users/profile` | View or update profile |
| User | `GET /users/myBookings` | View personal bookings |
| User | `GET/POST/PUT/DELETE /users/guests` | Manage saved guests |
| Admin | `/admin/hotels` | Hotel management |
| Admin | `GET /admin/hotels/{id}/bookings` | View bookings for a hotel |
| Admin | `GET /admin/hotels/{id}/reports` | View revenue report |
| Admin | `/admin/hotels/{id}/rooms` | Room management |
| Admin | `GET/PATCH /admin/inventory/rooms/{roomId}` | View or update inventory |
| Webhook | `POST /webhook/payment` | Stripe payment webhook with signature verification |

Swagger UI: `http://localhost:8080/api/v1/swagger-ui/index.html`

## Getting Started

### Prerequisites

- Java 21
- PostgreSQL
- Stripe account in test mode
- Stripe CLI for local webhook testing

### 1. Clone the Repository

```bash
git clone https://github.com/devendra-coder/AirBnb.git
cd AirBnb/AirBnb
```

The Spring Boot Maven project is nested inside the repository.

### 2. Create the Database

Create a PostgreSQL database named `airBnb` and ensure your local PostgreSQL credentials can connect to it.

### 3. Configure Environment Variables

The application reads secrets from environment variables rather than hardcoding them in source files.

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | PostgreSQL password |
| `JWT_SECRET_KEY` | Long, randomly generated JWT signing key |
| `STRIPE_SECRET_KEY` | Stripe test secret key |
| `STRIPE_WEBHOOK_SECRET` | Signing secret printed by Stripe CLI for the local listener |
| `FRONTEND_URL` | Optional redirect base URL; defaults to `http://localhost:8080` |

Set these variables in your IDE's run configuration or terminal environment. Do not commit real credentials or paste them into public issues.

### 4. Run the Application

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux:

```bash
./mvnw spring-boot:run
```

The application is configured to update the database schema with Hibernate (`spring.jpa.hibernate.ddl-auto=update`).

### 5. Start the Stripe Webhook Listener

Keep Spring Boot running, open a **second terminal**, and run:

```bash
stripe listen --events checkout.session.completed --forward-to localhost:8080/api/v1/webhook/payment
```

The Stripe CLI prints a local webhook signing secret beginning with `whsec_`. Set that value as `STRIPE_WEBHOOK_SECRET` for the Spring Boot application, then restart the application so it loads the new value.

Keep the listener running while testing. The command can be run from any working directory as long as the Stripe CLI is installed.

### 6. Try the Payment Flow

1. Register or sign in as a hotel manager, create a hotel and room, and activate the hotel.
2. Register or sign in as a guest and search for hotels.
3. Call `POST /bookings/init`, then `POST /bookings/{id}/addGuests`, then `POST /bookings/{id}/payments`.
4. Open the returned Stripe Checkout URL and use Stripe's test card `4242 4242 4242 4242` with a future expiry date and any valid test CVC.
5. Watch the Stripe CLI and application logs for `checkout.session.completed`.
6. Check `POST /bookings/{id}/status`; it should report `CONFIRMED` when the webhook is configured and processed successfully.

Use test-mode credentials only for local testing.

## Verification Scenarios

These scenarios can be tested manually with Postman or Swagger UI. They are **manual checks**, not claims of automated test coverage.

| Scenario | Steps | Expected Result |
|---|---|---|
| Half-open stays | With one room available, book Dec 1 → Dec 3, then Dec 3 → Dec 5 | Both bookings can succeed because the first booking excludes Dec 3 |
| Nights charged | Book Dec 1 → Dec 3 | Two nights are reserved and charged |
| Invalid dates | Book or search with checkout on or before check-in | Request is rejected |
| Overbooking | Have two guests attempt to book the last room concurrently | At most one can reserve the same inventory |
| Duplicate webhook | Resend a successful checkout event | An already confirmed booking is not confirmed twice |
| Cancellation | Cancel a confirmed booking | Booking is cancelled and inventory is released if cancellation completes successfully; verify refund status separately |

## Current Limitations and Next Steps

- Reserved inventory is not automatically released when a guest abandons checkout; an `EXPIRED` status exists, but an expiry job is not yet implemented.
- Automated test coverage is limited; add focused tests for inventory concurrency, booking date boundaries, duplicate webhooks, and cancellation/refund failure scenarios.
- Hotel search uses precomputed minimum-price data and does not currently guarantee that every returned hotel has availability for the requested dates. Availability is checked during booking initialization.
- Refund processing and database changes are not atomic across Stripe and PostgreSQL; retries and reconciliation would improve reliability.
- Docker packaging and deployment are not yet included.

---

## 👨‍💻 Author

**Devendra Singh**

Java Backend Developer | Spring Boot | PostgreSQL | REST APIs

[![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat&logo=github&logoColor=white)](https://github.com/devendra-coder) 
[![Gmail](https://img.shields.io/badge/Gmail-D14836?logo=gmail&logoColor=white)](devendras162002@gmail.com)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=flat&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/devendra-singh-adhikari)

