package com.aiet.theatre.service;

import com.aiet.theatre.entity.TheatreBooking;
import com.aiet.theatre.repository.TheatreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TheatreServiceImplTest {

    @Mock
    private TheatreRepository theatreRepository;

    @InjectMocks
    private TheatreServiceImpl theatreService;

    @Test
    void getBookingByIdThrowsWhenBookingDoesNotExist() {
        when(theatreRepository.findById(999)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> theatreService.getBookingById(999));
    }

    @Test
    void repositoryCanReturnSavedBooking() {
        TheatreBooking booking = new TheatreBooking();
        booking.setBookingID(1);
        booking.setCustomerName("Test Customer");
        booking.setMovieName("Test Movie");
        booking.setShowDate(LocalDate.of(2026, 12, 1));
        booking.setShowTime("06:30 PM");
        booking.setSeatsBooked(2);
        booking.setTotalAmount(new java.math.BigDecimal("300.00"));

        when(theatreRepository.save(any(TheatreBooking.class))).thenReturn(booking);
        assertEquals(1, theatreRepository.save(booking).getBookingID());
    }
}
