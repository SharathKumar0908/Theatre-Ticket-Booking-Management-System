# Theatre Ticket Booking Management System

**Technology:** Java 21, Spring Boot 3.4.5, Spring Web, Spring Data JPA, Hibernate, MySQL 8, Maven, Swagger UI.

This project follows the four-layer structure and exact Theatre Ticket Booking REST API specification supplied in the assignment PDF.

## 1. Teacher specification preserved

### Layer 4 – Database
Table: `TheatreBookings`

Columns:
- `BookingID` INT, PRIMARY KEY, AUTO_INCREMENT
- `CustomerName` VARCHAR(100), NOT NULL
- `MovieName` VARCHAR(100), NOT NULL
- `ShowDate` DATE, NOT NULL
- `ShowTime` VARCHAR(20), NOT NULL
- `SeatsBooked` INT, NOT NULL
- `TotalAmount` DECIMAL(10,2), NOT NULL

No extra database columns are added.

### Layer 3 – Persistence
- Entity: `TheatreBooking`
- Repository: `TheatreRepository extends JpaRepository<TheatreBooking, Integer>`
- Required query methods:
  - `findByShowDate(LocalDate showDate)`
  - `findByMovieNameIgnoreCase(String movieName)`
  - `findByCustomerNameIgnoreCase(String customerName)`

### Layer 2 – Business Logic
- `TheatreService` interface and `TheatreServiceImpl` implementation
- Seats booked must be greater than zero.
- Show-time format is validated.
- `TotalAmount = SeatsBooked × UnitPrice`.
- Unit price is configured in `application.properties` (default 150.00); it is not a new table column.

### Layer 1 – REST API
| Operation | HTTP | Path | Input |
|---|---|---|---|
| BookingAdd | POST | `/api/v1/theatre-bookings` | JSON body |
| BookingDisplay | GET | `/api/v1/theatre-bookings` | None |
| BookingGetById | GET | `/api/v1/theatre-bookings/{id}` | Path id |
| BookingUpdate | PUT | `/api/v1/theatre-bookings/{id}` | Path id + JSON body |
| BookingCancel | DELETE | `/api/v1/theatre-bookings/{id}` | Path id |
| Rep: Date | GET | `/api/v1/theatre-bookings/reports/date` | `showDate` |
| Rep: Movie | GET | `/api/v1/theatre-bookings/reports/movie` | `movieName` |
| Rep: Customer | GET | `/api/v1/theatre-bookings/reports/customer` | `customerName` |

Expected status codes: POST 201, GET/PUT 200, DELETE 204.

## 2. Additional implementation quality
The following additions improve project quality without changing the teacher's required table or API paths:
- The specified `TheatreBookingDTO` is used for request and response payloads, with validation annotations and clear validation messages.
- Centralized exception handling with useful HTTP error responses.
- Service-layer transaction management.
- Logging for add, update and cancel operations.
- Swagger UI for API demonstration.
- Postman collection for testing all eight endpoints.
- Unit-test starter for service logic.

## 3. Requirements
- JDK 21 (your reported Java version 21 is suitable).
- MySQL Server 8.x.
- Eclipse IDE with Maven support (or another Java IDE).
- Internet connection for the first Maven dependency download.

## 4. Configure MySQL
Open `src/main/resources/application.properties` and change:
```properties
spring.datasource.username=root
spring.datasource.password=root
```
Set the password to the one configured on your computer. Do not share your database password.

Run the SQL script `database/theatre_booking_schema.sql` in MySQL Workbench, or allow the configured JDBC URL to create the database and Hibernate to create/update the table.

## 5. Import into Eclipse
1. Extract the ZIP file.
2. Open Eclipse.
3. Select **File → Import → Maven → Existing Maven Projects**.
4. Browse to the extracted `TheatreTicketBookingSystem_Advanced` folder.
5. Select `pom.xml`, then click **Finish**.
6. Wait for Maven dependencies to download.
7. Open `TheatreBookingApplication.java`.
8. Right-click → **Run As → Java Application** (or Spring Boot App if Spring Tools is installed).

## 6. Test the API
After the application starts:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- API docs: `http://localhost:8080/api-docs`

Import `postman/TheatreBooking.postman_collection.json` into Postman to test the APIs.

### Sample POST JSON
```json
{
  "customerName": "Rahul",
  "movieName": "Kantara",
  "showDate": "2026-12-01",
  "showTime": "06:30 PM",
  "seatsBooked": 2
}
```
With the default unit price 150.00, the service calculates `TotalAmount` as 300.00. The request body uses `TheatreBookingDTO`, as specified. Do not send `totalAmount` from the client; the service calculates it.

## 7. Common errors
- **Access denied for user root:** correct username/password in `application.properties`.
- **Communications link failure:** make sure the MySQL80 service is running.
- **Port 8080 already in use:** stop the other application using port 8080 or change `server.port`.
- **Maven dependency errors:** check internet access, then in Eclipse right-click project → Maven → Update Project.

## 8. Important
This ZIP is a prepared source project. It has not been run against your laptop's local MySQL configuration. First import it, set your actual MySQL password, run it, and verify all endpoints before submission. Understand the four layers so you can explain them in your individual project viva.
