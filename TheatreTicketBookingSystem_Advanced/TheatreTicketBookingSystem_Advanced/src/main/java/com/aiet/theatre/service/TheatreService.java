package com.aiet.theatre.service;

import com.aiet.theatre.dto.TheatreBookingDTO;
import java.time.LocalDate;
import java.util.List;

public interface TheatreService {
    TheatreBookingDTO addBooking(TheatreBookingDTO request);
    List<TheatreBookingDTO> displayBookings();
    TheatreBookingDTO getBookingById(Integer id);
    TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO request);
    void cancelBooking(Integer id);
    List<TheatreBookingDTO> getBookingsByDate(LocalDate showDate);
    List<TheatreBookingDTO> getBookingsByMovie(String movieName);
    List<TheatreBookingDTO> getBookingsByCustomer(String customerName);
}
