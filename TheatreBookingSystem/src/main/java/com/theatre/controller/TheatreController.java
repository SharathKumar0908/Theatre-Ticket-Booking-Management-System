package com.theatre.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.theatre.dto.BookingSummaryDTO;
import com.theatre.dto.HallConfigDTO;
import com.theatre.dto.TheatreBookingDTO;
import com.theatre.service.TheatreService;

/**
 * REST endpoints for theatre bookings.
 * Base path: /api/v1/theatre-bookings (as given in the project specification).
 */
@RestController
@RequestMapping("/api/v1/theatre-bookings")
@Validated
@CrossOrigin
public class TheatreController {

    private final TheatreService service;

    public TheatreController(TheatreService service) {
        this.service = service;
    }

    // ───────────────────────────── CRUD ─────────────────────────────────────

    /** BookingAdd - 201 Created */
    @PostMapping
    public ResponseEntity<TheatreBookingDTO> addBooking(@Valid @RequestBody TheatreBookingDTO dto) {
        TheatreBookingDTO created = service.createBooking(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getBookingId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** BookingDisplay - 200 OK */
    @GetMapping
    public ResponseEntity<List<TheatreBookingDTO>> getAllBookings() {
        return ResponseEntity.ok(service.getAllBookings());
    }

    /** BookingGetById - 200 OK / 404 */
    @GetMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> getBookingById(@PathVariable Integer id) {
        return ResponseEntity.ok(service.getBookingById(id));
    }

    /** BookingUpdate - 200 OK / 404 */
    @PutMapping("/{id}")
    public ResponseEntity<TheatreBookingDTO> updateBooking(@PathVariable Integer id,
                                                           @Valid @RequestBody TheatreBookingDTO dto) {
        return ResponseEntity.ok(service.updateBooking(id, dto));
    }

    /** BookingCancel - 204 No Content / 404 */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelBooking(@PathVariable Integer id) {
        service.deleteBooking(id);
        return ResponseEntity.noContent().build();
    }

    // ───────────────────────────── Reports ──────────────────────────────────

    /** Rep: Date  ->  GET /reports/date?showDate=2026-12-05 */
    @GetMapping("/reports/date")
    public ResponseEntity<List<TheatreBookingDTO>> reportByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate) {
        return ResponseEntity.ok(service.getBookingsByShowDate(showDate));
    }

    /** Rep: Movie  ->  GET /reports/movie?movieName=Inception */
    @GetMapping("/reports/movie")
    public ResponseEntity<List<TheatreBookingDTO>> reportByMovie(
            @RequestParam @NotBlank(message = "Movie name is required") String movieName) {
        return ResponseEntity.ok(service.getBookingsByMovie(movieName));
    }

    /** Rep: Customer  ->  GET /reports/customer?customerName=Aarav Sharma */
    @GetMapping("/reports/customer")
    public ResponseEntity<List<TheatreBookingDTO>> reportByCustomer(
            @RequestParam @NotBlank(message = "Customer name is required") String customerName) {
        return ResponseEntity.ok(service.getBookingsByCustomer(customerName));
    }

    /** Extra: dashboard totals. */
    @GetMapping("/reports/summary")
    public ResponseEntity<BookingSummaryDTO> summary() {
        return ResponseEntity.ok(service.getSummary());
    }

    // ───────────────────────────── Seat map helpers ─────────────────────────

    /** Seats already sold for one show (used to grey them out in the seat map). */
    @GetMapping("/seats/booked")
    public ResponseEntity<List<String>> bookedSeats(
            @RequestParam @NotBlank(message = "Movie name is required") String movieName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate showDate,
            @RequestParam @NotBlank(message = "Show time is required") String showTime,
            @RequestParam(required = false) Integer excludeId) {
        return ResponseEntity.ok(service.getBookedSeats(movieName, showDate, showTime, excludeId));
    }

    /** Distinct movie names already booked (auto-suggest in the form). */
    @GetMapping("/movies")
    public ResponseEntity<List<String>> movies() {
        return ResponseEntity.ok(service.getMovieNames());
    }

    /** Hall layout + default ticket price. */
    @GetMapping("/hall")
    public ResponseEntity<HallConfigDTO> hall() {
        return ResponseEntity.ok(service.getHallConfig());
    }
}
