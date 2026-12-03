package com.theatre.service;

import java.time.LocalDate;
import java.util.List;

import com.theatre.dto.BookingSummaryDTO;
import com.theatre.dto.HallConfigDTO;
import com.theatre.dto.TheatreBookingDTO;

/** Business operations for theatre reservations and ticket queries. */
public interface TheatreService {

    // CRUD
    TheatreBookingDTO createBooking(TheatreBookingDTO dto);

    List<TheatreBookingDTO> getAllBookings();

    TheatreBookingDTO getBookingById(Integer id);

    TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO dto);

    void deleteBooking(Integer id);

    // Reports
    List<TheatreBookingDTO> getBookingsByShowDate(LocalDate showDate);

    List<TheatreBookingDTO> getBookingsByMovie(String movieName);

    List<TheatreBookingDTO> getBookingsByCustomer(String customerName);

    BookingSummaryDTO getSummary();

    // Seat map support
    List<String> getBookedSeats(String movieName, LocalDate showDate, String showTime, Integer excludeBookingId);

    List<String> getMovieNames();

    HallConfigDTO getHallConfig();
}
