# Sportres – sports venue booking

A course project: a REST API in Spring Boot with a simple web client (HTML + JavaScript).
Users browse sports venues, book time slots and rent equipment with them; an administrator
manages venues, sports and equipment, including which equipment each venue offers.

## Technology

- Java 21+, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security)
- MySQL / MariaDB, schema versioned with Flyway
- JWT (HS256) via Spring Security OAuth2 Resource Server
- Swagger UI (springdoc-openapi)
- Tests: JUnit 5, Mockito, MockMvc, in-memory H2
- Frontend: plain HTML, CSS and JavaScript (ES modules), served by the same application

## Running

1. Start a database server (MySQL 8+ or MariaDB) and prepare the database and account once:

   ```
   mysql -u root -p < db/setup.sql
   ```

   The script creates the `sportres` database and the `sportres` / `sportres` user. Tables and
   seed data are created by the application on startup (Flyway).
2. The connection can be changed with environment variables (in IntelliJ: *Run → Edit Configurations → Environment variables*):

   | Variable | Default |
   |---|---|
   | `DB_URL` | `jdbc:mariadb://localhost:3306/sportres` |
   | `DB_USER` | `sportres` |
   | `DB_PASSWORD` | `sportres` |
   | `JWT_SECRET` | development key – set your own in production (min. 32 characters) |

   The project bundles drivers for both MariaDB and MySQL; the URL decides which one is used.
   For a MySQL server set `DB_URL=jdbc:mysql://localhost:3306/sportres`.

3. Start the application:
   - in IntelliJ IDEA: *File → Open* → the project folder, then run the `SportresApplication` class,
   - or from a terminal: `./mvnw spring-boot:run`.

| What | Address |
|---|---|
| Web client | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

On the first start Flyway creates the tables and fills in the seed data, and the application
creates the demo accounts:

| Role | E-mail | Password |
|---|---|---|
| ADMIN | `admin@sportres.cz` | `Admin123!` |
| USER | `user@sportres.cz` | `User1234!` |

The tests (`./mvnw test`) run on in-memory H2 and need no database server.

## Data model

Eight tables and three M:N relationships – the plain join tables `venue_sport` and
`venue_equipment` (which equipment a venue offers for rent) and `reservation_equipment`, a
relationship with an attribute (the rented quantity).

```mermaid
erDiagram
    APP_USER ||--o{ RESERVATION : "creates"
    VENUE ||--o{ RESERVATION : "is booked by"
    VENUE ||--o{ VENUE_SPORT : ""
    SPORT ||--o{ VENUE_SPORT : ""
    VENUE ||--o{ VENUE_EQUIPMENT : ""
    EQUIPMENT ||--o{ VENUE_EQUIPMENT : ""
    RESERVATION ||--o{ RESERVATION_EQUIPMENT : ""
    EQUIPMENT ||--o{ RESERVATION_EQUIPMENT : ""

    APP_USER { bigint id PK
               varchar email UK
               varchar password_hash
               varchar full_name
               varchar role }
    SPORT { bigint id PK
            varchar name UK }
    VENUE { bigint id PK
            varchar name
            varchar address
            varchar city
            varchar surface
            bit indoor
            int capacity
            decimal hourly_price
            time opens_at
            time closes_at }
    VENUE_SPORT { bigint venue_id PK,FK
                  bigint sport_id PK,FK }
    VENUE_EQUIPMENT { bigint venue_id PK,FK
                      bigint equipment_id PK,FK }
    EQUIPMENT { bigint id PK
                varchar name UK
                decimal rental_price
                int total_quantity }
    RESERVATION { bigint id PK
                  bigint user_id FK
                  bigint venue_id FK
                  datetime start_time
                  datetime end_time
                  varchar status
                  decimal total_price
                  varchar note
                  datetime created_at }
    RESERVATION_EQUIPMENT { bigint reservation_id PK,FK
                            bigint equipment_id PK,FK
                            int quantity }
```

## API

| Method and path | Access | Description |
|---|---|---|
| `POST /api/auth/register` | public | sign up, returns a JWT |
| `POST /api/auth/login` | public | log in, returns a JWT |
| `GET /api/users/me` | authenticated | profile |
| `GET /api/users` | ADMIN | paginated list of users |
| `GET /api/venues` | public | **pagination, sorting, filter** |
| `GET /api/venues/{id}` | public | detail including sports and offered equipment |
| `GET /api/venues/{id}/availability?date=` | public | occupied time slots on the given day |
| `POST`, `PUT`, `DELETE /api/venues[/{id}]` | ADMIN | management, including assigned sports (`sportIds`) and offered equipment (`equipmentIds`) |
| `GET /api/sports`, `/api/equipment` (+ `/{id}`) | public | catalogs |
| `POST`, `PUT`, `DELETE /api/sports`, `/api/equipment` | ADMIN | catalog management |
| `GET /api/reservations` | authenticated | **pagination, sorting, filter**; users see only their own |
| `GET /api/reservations/{id}` | owner / ADMIN | detail |
| `POST /api/reservations` | authenticated | create, including equipment |
| `PUT /api/reservations/{id}` | owner / ADMIN | change the time, venue and equipment |
| `DELETE /api/reservations/{id}` | owner / ADMIN | cancel (status `CANCELLED`, the record stays in history) |

The token is sent in the `Authorization: Bearer <token>` header.

### Pagination and sorting

`?page=0&size=10&sort=hourlyPrice,desc` – the response has the shape
`{ "content": [...], "page": 0, "size": 10, "totalElements": 14, "totalPages": 2 }`.

### Advanced filter

The `filter` parameter of `GET /api/venues` and `GET /api/reservations`.

| Operator | Meaning | Example |
|---|---|---|
| `eq`, `ne` | equal, not equal | `city eq 'Ostrava'` |
| `gt`, `ge`, `lt`, `le` | comparison | `hourlyPrice le 400` |
| `in` | any of the values | `surface in (CLAY, GRASS)` |
| `ct` | contains (case-insensitive) | `name ct 'hall'` |
| `sw` | starts with | `name sw 'Opava'` |
| `cv` | collection contains an element | `sports cv 'Tennis'` |

Conditions can be combined with `AND` and `OR` (AND binds tighter) and grouped with parentheses:

```
GET /api/venues?filter=(city eq 'Ostrava' OR city eq 'Opava') AND hourlyPrice le 500 AND sports cv 'Tennis'
GET /api/venues?filter=equipment cv 'Tennis racket' AND indoor eq true
GET /api/reservations?filter=status eq CONFIRMED AND startTime ge 2027-01-01T00:00
```

Venue fields: `id, name, address, city, surface, indoor, capacity, hourlyPrice, opensAt, closesAt, sports (cv), equipment (cv)`.
Reservation fields: `id, status, startTime, endTime, totalPrice, venueId, venueName, city, userEmail, equipment (cv)`.

Only the listed fields can be filtered by; an unknown field, a syntax error or a value of the
wrong type returns `400`.

### Error responses

All errors use the RFC 7807 format (`application/problem+json`); validation errors additionally
carry an `errors` map:

```json
{ "status": 400, "title": "Bad Request", "detail": "The request contains invalid data",
  "errors": { "name": "Name is required", "capacity": "Capacity must be at least 1" } }
```

| Code | When |
|---|---|
| 400 | invalid or incomplete data, unreadable JSON, invalid filter or sort, equipment not offered by the venue |
| 401 | missing or invalid token, wrong credentials |
| 403 | insufficient role, another user's reservation |
| 404 | the record does not exist |
| 405 | unsupported HTTP method |
| 409 | time collision, insufficient equipment, duplicate name or e-mail, deleting a record that is in use |

### Reservation rules

- starts in the future, ends after it starts, on a single day, at least 30 minutes, within the venue's opening hours,
- confirmed reservations of one venue must not overlap (back-to-back slots are fine),
- only equipment offered by the booked venue can be rented,
- equipment can be rented only up to the number of pieces free at that time across all reservations,
- price = proportional part of the hourly rate + equipment rental,
- a cancelled or already started reservation cannot be changed.

## Architecture

```
cz.sportres
├── controller   REST layer – HTTP, input validation, DTOs
├── service      service interfaces, reservation rules, price calculation
│   └── impl     service implementations, transactions
├── repository   Spring Data JPA
├── domain       entities and enums
├── dto          requests and responses (Java records)
├── mapper       entity to DTO mapping
├── filter       lexer, parser and translation of the filter into a JPA Specification
├── security     security configuration, JWT issuing, current user
├── exception    domain exceptions and their mapping to HTTP responses
└── config       OpenAPI, clock, demo accounts
```

Controllers depend only on service interfaces and entities never leave the service layer. The
`filter` package knows nothing about the domain – each service hands it the list of fields it
allows filtering by.

The frontend lives in `src/main/resources/static`: `js/api.js` (API calls), `js/session.js`
(token), `js/app.js` (router) and the views in `js/views`.
