# CineBook - Theatre Ticket Booking Management System

Spring Boot REST API + Spring Data JPA + MySQL, with a Bootstrap 5 / vanilla-JS frontend that includes a
BookMyShow-style seat map.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 8+ (runs on 17/21), Spring Boot 2.7, Spring Web, Spring Data JPA, Bean Validation |
| Database | MySQL 8 (H2 in MySQL mode for automated tests) |
| Frontend | HTML5, Bootstrap 5, Bootstrap Icons, vanilla JS (`fetch`) |
| Build | Maven |

Architecture: `Controller -> Service -> Repository -> Entity`, plus DTOs, a mapper, and a global exception handler.

## Database

Table `TheatreBookings` (created automatically by Hibernate; `database/schema.sql` is provided too):

| Column | Type | Notes |
|---|---|---|
| BookingID | INT, PK, AUTO_INCREMENT | |
| CustomerName | VARCHAR(100) | |
| MovieName | VARCHAR(100) | |
| ShowDate | DATE | |
| ShowTime | VARCHAR(20) | stored as `hh:mm AM/PM` |
| SeatsBooked | INT | |
| TotalAmount | DECIMAL(10,2) | calculated: SeatsBooked x UnitPrice |
| SeatNumbers | VARCHAR(255) | extra - e.g. `D4,D5,D6` |
| UnitPrice | DECIMAL(10,2) | extra - price per ticket |

## Run it in Eclipse

1. Install **JDK 8+** and **MySQL**; start MySQL.
2. Eclipse: **File -> Import -> Maven -> Existing Maven Projects** -> select this folder -> Finish
   (use Eclipse for Enterprise Java, or install the Spring Tools plugin from the Marketplace).
3. Open `src/main/resources/application.properties` and set your MySQL password (`spring.datasource.password`),
   or set the `DB_PASSWORD` environment variable. The database `theatre_db` is created automatically.
4. Right-click `TheatreBookingApplication.java` -> **Run As -> Java Application** (or Spring Boot App).
5. Open **http://localhost:8080/** .

Run the automated tests: right-click the project -> **Run As -> Maven test** (or `mvn test`).

On first start 6 demo bookings are inserted when the table is empty
(set `theatre.seed-data=false` to disable).

## REST API  (base: `/api/v1/theatre-bookings`)

| Operation | Method & path | Success | Errors |
|---|---|---|---|
| BookingAdd | `POST /` | 201 + `Location` header | 400, 409 |
| BookingDisplay | `GET /` | 200 | |
| Get by ID | `GET /{id}` | 200 | 404 |
| BookingUpdate | `PUT /{id}` | 200 | 400, 404, 409 |
| BookingCancel | `DELETE /{id}` | 204 | 404 |
| Report by date | `GET /reports/date?showDate=yyyy-MM-dd` | 200 | 400 |
| Report by movie | `GET /reports/movie?movieName=...` | 200 (case-insensitive) | 400 |
| Report by customer | `GET /reports/customer?customerName=...` | 200 (case-insensitive) | 400 |
| Dashboard totals | `GET /reports/summary` | 200 | |
| Booked seats of a show | `GET /seats/booked?movieName&showDate&showTime[&excludeId]` | 200 | 400 |
| Movie names | `GET /movies` | 200 | |
| Hall layout | `GET /hall` | 200 | |

Sample request:

```json
POST /api/v1/theatre-bookings
{
  "customerName": "Aarav Sharma",
  "movieName": "Interstellar",
  "showDate": "2026-12-05",
  "showTime": "06:30 PM",
  "seatNumbers": ["D4", "D5", "D6"],
  "unitPrice": 250
}
```

Response: `201 Created`, with `bookingId`, `seatsBooked: 3` and `totalAmount: 750.00` (calculated by the server).

Every error uses one JSON shape:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed",
  "path": "/api/v1/theatre-bookings", "fieldErrors": { "unitPrice": "Unit price must be greater than 0" } }
```

## Validation

| Rule | Client (JS) | Server |
|---|---|---|
| Customer name required, 2-100 letters | yes | Bean Validation + service |
| Movie name required, max 100 | yes | yes |
| Show date required, not in the past | yes | yes (service) |
| Show time in `hh:mm AM/PM`; today's show must not have started | yes | yes |
| Seats booked > 0, max 10 per booking | yes | yes |
| Seat must exist in the hall (rows A-H, 1-10) | map only offers valid seats | yes |
| A seat cannot be sold twice for the same movie + date + time | booked seats disabled | yes -> **409** |
| Unit price > 0 | yes | yes |
| TotalAmount = SeatsBooked x UnitPrice | shown live | calculated by server (client value ignored) |
| Malformed JSON / bad parameter types | - | 400 with clear message |

## Frontend

* `index.html` - booking form, hall seat map, bookings table (edit / cancel with confirmation), three reports, live stats
* Seat map: select up to 10 seats, booked seats are greyed out and refresh when movie, date or time changes.
  Hovering the hall tilts it in 3D and magnifies nearby seats like the macOS Dock. This is the only decorative
  effect; it is disabled for touch devices and for users who prefer reduced motion.

## Tests

* `TheatreServiceImplTest` - unit tests for the business rules (Mockito)
* `TheatreControllerIntegrationTest` - MockMvc + H2: status codes, validation, conflict, reports, seat endpoints

## Project layout

```
src/main/java/com/theatre
  controller/  service/  repository/  entity/  dto/  mapper/  exception/  config/  util/
src/main/resources
  application.properties   static/{index.html, css/style.css, js/app.js}
src/test/java/com/theatre   service/ controller/
database/schema.sql
```

## Screenshots
live link

[theater-booking-system-production-f0bc23a3.up.railway.app](https://theater-booking-system-production-f0bc23a3.up.railway.app/)


See `docs/screenshots/` - live execution (form + seat map, bookings table, the three reports) and the MySQL
`TheatreBookings` table. Add them with `![Seat map](docs/screenshots/01-booking-form-and-seat-map.png)`.

output1:<img width="1848" height="972" alt="output-1" src="https://github.com/user-attachments/assets/3ac2eec6-eb71-4cb9-b07e-ecc5534d31d5" />

output2:<img width="1898" height="933" alt="output-2" src="https://github.com/user-attachments/assets/07b02f6c-0eb9-4417-8304-0fd975537053" />

output3:<img width="1886" height="957" alt="output-3" src="https://github.com/user-attachments/assets/880e7d98-fa9b-4afc-be25-4db5758b6cfa" />

output4:<img width="1875" height="956" alt="report by date" src="https://github.com/user-attachments/assets/ba282681-4703-4c2c-bf4e-3b384d2f0bc7" />

output5:<img width="1875" height="959" alt="report by movie" src="https://github.com/user-attachments/assets/39e91036-9901-44a6-9ee3-d371b3f8baae" />

output6:<img width="1870" height="955" alt="report by name" src="https://github.com/user-attachments/assets/75bfce99-3925-47e6-8d94-a56f8b0186a7" />






