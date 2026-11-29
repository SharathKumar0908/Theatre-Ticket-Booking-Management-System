package com.aiet.theatre.controller;

import com.aiet.theatre.dto.TheatreBookingDTO;
import com.aiet.theatre.service.TheatreService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/theatre-bookings")
public class TheatreController {

    private final TheatreService theatreService;

    public TheatreController(TheatreService theatreService) {
        this.theatreService = theatreService;
    }

    // BookingAdd
    @PostMapping
    public ResponseEntity<TheatreBookingDTO> bookingAdd(
            @Valid @RequestBody TheatreBookingDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(theatreService.addBooking(request));
    }

    // BookingDisplay
    @GetMapping
    public ResponseEntity<List<TheatreBookingDTO>> bookingDisplay() {
        return ResponseEntity.ok(theatreService.displayBookings());
    }

    // BookingGetById
    @GetMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> bookingGetById(@PathVariable Integer id) {
        return ResponseEntity.ok(theatreService.getBookingById(id));
    }

    // BookingUpdate
    @PutMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> bookingUpdate(
            @PathVariable Integer id,
            @Valid @RequestBody TheatreBookingDTO request) {
        return ResponseEntity.ok(theatreService.updateBooking(id, request));
    }

    // BookingCancel
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> bookingCancel(@PathVariable Integer id) {
        theatreService.cancelBooking(id);
        return ResponseEntity.noContent().build();
    }

    // Rep: Date
    @GetMapping("/reports/date")
    public ResponseEntity<List<TheatreBookingDTO>> reportByDate(
            @RequestParam("showDate")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate) {
        return ResponseEntity.ok(theatreService.getBookingsByDate(showDate));
    }

    // Rep: Movie
    @GetMapping("/reports/movie")
    public ResponseEntity<List<TheatreBookingDTO>> reportByMovie(
            @RequestParam("movieName") String movieName) {
        return ResponseEntity.ok(theatreService.getBookingsByMovie(movieName));
    }

    // Rep: Customer
    @GetMapping("/reports/customer")
    public ResponseEntity<List<TheatreBookingDTO>> reportByCustomer(
            @RequestParam("customerName") String customerName) {
        return ResponseEntity.ok(theatreService.getBookingsByCustomer(customerName));
    }
}
