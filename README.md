# Sportres – rezervace sportovišť

Zápočtový projekt: REST API ve Spring Bootu s jednoduchým webovým klientem (HTML + JavaScript).
Uživatelé si prohlížejí sportoviště, rezervují termíny a půjčují si k nim vybavení; správce
spravuje sportoviště, sporty a vybavení.

## Technologie

- Java 21+, Spring Boot 4.2 (Web MVC, Data JPA, Validation, Security)
- MySQL / MariaDB, schéma verzované přes Flyway
- JWT (HS256) přes Spring Security OAuth2 Resource Server
- Swagger UI (springdoc-openapi)
- Testy: JUnit 5, Mockito, MockMvc, H2 v paměti
- Frontend: čisté HTML, CSS a JavaScript (ES moduly), servíruje ho stejná aplikace

## Spuštění

1. Spusťte databázový server (MySQL 8+ nebo MariaDB) a jednorázově připravte databázi a účet:

   ```
   mysql -u root -p < db/setup.sql
   ```

   Skript vytvoří databázi `sportres` a uživatele `sportres` / `sportres`. Tabulky a výchozí data
   vytvoří při startu aplikace (Flyway).
2. Připojení lze změnit proměnnými prostředí (v IntelliJ: *Run → Edit Configurations → Environment variables*):

   | Proměnná | Výchozí hodnota |
   |---|---|
   | `DB_URL` | `jdbc:mariadb://localhost:3306/sportres` |
   | `DB_USER` | `sportres` |
   | `DB_PASSWORD` | `sportres` |
   | `JWT_SECRET` | vývojový klíč – v ostrém provozu nastavte vlastní (min. 32 znaků) |

   Projekt obsahuje ovladače pro MariaDB i MySQL, vybírá se podle URL. Pro server MySQL nastavte
   `DB_URL=jdbc:mysql://localhost:3306/sportres`.

3. Spusťte aplikaci:
   - v IntelliJ IDEA: *File → Open* → složka projektu, poté spustit třídu `SportresApplication`,
   - nebo z terminálu: `./mvnw spring-boot:run`.

| Co | Adresa |
|---|---|
| Webový klient | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

Při prvním startu Flyway vytvoří tabulky a naplní číselníky, aplikace založí ukázkové účty:

| Role | E-mail | Heslo |
|---|---|---|
| ADMIN | `admin@sportres.cz` | `Admin123!` |
| USER | `user@sportres.cz` | `User1234!` |

Testy (`./mvnw test`) běží nad H2 v paměti a databázový server nepotřebují.

## Datový model

Sedm tabulek, dvě vazby M:N – čistá spojovací tabulka `venue_sport` a vazba s atributem
`reservation_equipment` (počet půjčených kusů).

```mermaid
erDiagram
    APP_USER ||--o{ RESERVATION : "vytváří"
    VENUE ||--o{ RESERVATION : "je rezervováno"
    VENUE ||--o{ VENUE_SPORT : ""
    SPORT ||--o{ VENUE_SPORT : ""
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

| Metoda a cesta | Přístup | Popis |
|---|---|---|
| `POST /api/auth/register` | veřejné | registrace, vrací JWT |
| `POST /api/auth/login` | veřejné | přihlášení, vrací JWT |
| `GET /api/users/me` | přihlášený | profil |
| `GET /api/users` | ADMIN | stránkovaný seznam uživatelů |
| `GET /api/venues` | veřejné | **stránkování, řazení, filtr** |
| `GET /api/venues/{id}` | veřejné | detail |
| `GET /api/venues/{id}/availability?date=` | veřejné | obsazené časy v daném dni |
| `POST`, `PUT`, `DELETE /api/venues[/{id}]` | ADMIN | správa včetně přiřazení sportů |
| `GET /api/sports`, `/api/equipment` (+ `/{id}`) | veřejné | číselníky |
| `POST`, `PUT`, `DELETE /api/sports`, `/api/equipment` | ADMIN | správa číselníků |
| `GET /api/reservations` | přihlášený | **stránkování, řazení, filtr**; uživatel vidí jen své |
| `GET /api/reservations/{id}` | vlastník / ADMIN | detail |
| `POST /api/reservations` | přihlášený | vytvoření včetně vybavení |
| `PUT /api/reservations/{id}` | vlastník / ADMIN | změna termínu, sportoviště, vybavení |
| `DELETE /api/reservations/{id}` | vlastník / ADMIN | zrušení (stav `CANCELLED`, záznam zůstává v historii) |

Token se posílá v hlavičce `Authorization: Bearer <token>`.

### Stránkování a řazení

`?page=0&size=10&sort=hourlyPrice,desc` – odpověď má tvar
`{ "content": [...], "page": 0, "size": 10, "totalElements": 14, "totalPages": 2 }`.

### Pokročilý filtr

Parametr `filter` u `GET /api/venues` a `GET /api/reservations`.

| Operátor | Význam | Příklad |
|---|---|---|
| `eq`, `ne` | rovná se, nerovná se | `city eq 'Ostrava'` |
| `gt`, `ge`, `lt`, `le` | porovnání | `hourlyPrice le 400` |
| `in` | jedna z hodnot | `surface in (CLAY, GRASS)` |
| `ct` | obsahuje (bez ohledu na velikost písmen) | `name ct 'hala'` |
| `sw` | začíná na | `name sw 'Tenis'` |
| `cv` | kolekce obsahuje prvek | `sports cv 'Tenis'` |

Podmínky lze spojovat přes `AND` a `OR` (AND má přednost) a závorkovat:

```
GET /api/venues?filter=(city eq 'Ostrava' OR city eq 'Opava') AND hourlyPrice le 500 AND sports cv 'Tenis'
GET /api/reservations?filter=status eq CONFIRMED AND startTime ge 2027-01-01T00:00
```

Pole sportovišť: `id, name, address, city, surface, indoor, capacity, hourlyPrice, opensAt, closesAt, sports (cv)`.
Pole rezervací: `id, status, startTime, endTime, totalPrice, venueId, venueName, city, userEmail, equipment (cv)`.

Filtrovat lze jen podle polí z tohoto seznamu; neznámé pole, chybná syntaxe nebo hodnota špatného
typu vrací `400`.

### Chybové odpovědi

Všechny chyby mají formát RFC 7807 (`application/problem+json`), chyby validace navíc mapu `errors`:

```json
{ "status": 400, "title": "Bad Request", "detail": "Požadavek obsahuje neplatná data",
  "errors": { "name": "Název je povinný", "capacity": "Kapacita musí být alespoň 1" } }
```

| Kód | Kdy |
|---|---|
| 400 | neplatná nebo neúplná data, nečitelný JSON, chybný filtr nebo řazení |
| 401 | chybí nebo je neplatný token, špatné přihlašovací údaje |
| 403 | nedostatečná role, cizí rezervace |
| 404 | záznam neexistuje |
| 405 | nepodporovaná HTTP metoda |
| 409 | kolize termínu, nedostatek vybavení, duplicitní název nebo e-mail, mazání používaného záznamu |

### Pravidla rezervací

- začátek v budoucnosti, konec po začátku, stejný den, alespoň 30 minut, v otevírací době sportoviště,
- na jednom sportovišti se potvrzené rezervace nesmí překrývat (navazující termíny jsou v pořádku),
- vybavení lze půjčit jen do počtu kusů, které jsou v daném čase volné napříč všemi rezervacemi,
- cena = poměrná část hodinové sazby + půjčovné za vybavení,
- zrušenou nebo již započatou rezervaci nelze měnit.

## Architektura

```
cz.sportres
├── controller   REST vrstva – HTTP, validace vstupu, DTO
├── service      rozhraní služeb, pravidla rezervací, výpočet ceny
│   └── impl     implementace služeb, transakce
├── repository   Spring Data JPA
├── domain       entity a výčty
├── dto          požadavky a odpovědi (Java recordy)
├── mapper       převod entit na DTO
├── filter       lexer, parser a překlad filtru na JPA Specification
├── security     konfigurace zabezpečení, vydávání JWT, přihlášený uživatel
├── exception    doménové výjimky a jejich převod na HTTP odpovědi
└── config       OpenAPI, hodiny, ukázkové účty
```

Controllery závisí jen na rozhraních služeb, entity neopouštějí servisní vrstvu. Balíček `filter`
o doméně neví nic – každá služba mu předá seznam polí, která dovoluje filtrovat.

Frontend je v `src/main/resources/static`: `js/api.js` (volání API), `js/session.js` (token),
`js/app.js` (router) a pohledy v `js/views`.
