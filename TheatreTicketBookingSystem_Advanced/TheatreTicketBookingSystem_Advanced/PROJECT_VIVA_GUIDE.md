# Project Viva – Simple Explanation

## Project introduction
My project is Theatre Ticket Booking Management System. It is developed using Java Spring Boot, Spring Data JPA and MySQL. It provides REST APIs to add, display, search, update and cancel theatre bookings.

## Explain the four layers
1. **Presentation Layer:** `TheatreController` receives HTTP requests and returns HTTP responses.
2. **Business Logic Layer:** `TheatreService` and `TheatreServiceImpl` validate booking data and calculate ticket amount.
3. **Persistence Layer:** `TheatreRepository` communicates with MySQL through Spring Data JPA.
4. **Database Layer:** MySQL stores booking information in `TheatreBookings`.

## Important viva questions
**1. What is Spring Boot?**  
Spring Boot is a Java framework used to create stand-alone applications with less configuration.

**2. What is REST API?**  
REST API allows applications to communicate using HTTP methods such as GET, POST, PUT and DELETE.

**3. What is JPA?**  
JPA is a Java specification for mapping Java objects to database tables.

**4. What is an Entity?**  
An entity is a Java class mapped to a database table. Here, `TheatreBooking` maps to `TheatreBookings`.

**5. What is JpaRepository?**  
It provides ready-made database operations such as save, findAll, findById and delete.

**6. What is DTO?**  
DTO means Data Transfer Object. It carries request and response data between the client and API.

**7. Why do we use a Service layer?**  
It keeps business rules separate from controller and repository code.

**8. How is TotalAmount calculated?**  
TotalAmount = SeatsBooked × UnitPrice. For example, 2 seats × ₹150 = ₹300.

**9. Why use @Transactional?**  
It manages a group of database operations as a transaction.

**10. Why use @Valid?**  
It triggers validation rules defined in the request DTO.

**11. What is the difference between POST and PUT?**  
POST creates a new booking. PUT updates an existing booking.

**12. What does HTTP 201 mean?**  
The request successfully created a resource.

**13. What does HTTP 204 mean?**  
The request succeeded and there is no response body, used here for cancellation.

**14. What is Swagger?**  
Swagger UI displays API endpoints and allows us to test them from a browser.

**15. Why are custom repository methods used?**  
They retrieve bookings by show date, movie name or customer name. IgnoreCase makes movie/customer name matching case-insensitive.
