-- Theatre Ticket Booking Management System - MySQL schema
-- (Hibernate creates this automatically with spring.jpa.hibernate.ddl-auto=update;
--  run this script only if you prefer to create the table manually.)

CREATE DATABASE IF NOT EXISTS theatre_db;
USE theatre_db;

CREATE TABLE IF NOT EXISTS TheatreBookings (
    BookingID    INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    CustomerName VARCHAR(100)   NOT NULL,
    MovieName    VARCHAR(100)   NOT NULL,
    ShowDate     DATE           NOT NULL,
    ShowTime     VARCHAR(20)    NOT NULL,
    SeatsBooked  INT            NOT NULL,
    TotalAmount  DECIMAL(10,2)  NOT NULL,
    -- extra columns (seat map + pricing support)
    SeatNumbers  VARCHAR(255)   NULL,
    UnitPrice    DECIMAL(10,2)  NULL
);

-- Useful sample queries behind the three report endpoints
-- SELECT * FROM TheatreBookings WHERE ShowDate = '2026-12-05';
-- SELECT * FROM TheatreBookings WHERE LOWER(MovieName) = LOWER('Inception');
-- SELECT * FROM TheatreBookings WHERE LOWER(CustomerName) = LOWER('Aarav Sharma');
