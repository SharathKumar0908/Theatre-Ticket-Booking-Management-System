package com.theatre.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.theatre.dto.TheatreBookingDTO;
import com.theatre.entity.TheatreBooking;
import com.theatre.exception.BookingConflictException;
import com.theatre.exception.BusinessValidationException;
import com.theatre.exception.ResourceNotFoundException;
import com.theatre.repository.TheatreRepository;

@ExtendWith(MockitoExtension.class)
class TheatreServiceImplTest {

    @Mock
    private TheatreRepository repository;

    private TheatreServiceImpl service;

    // "Now" is fixed at 2026-12-01 10:30 (Asia/Kolkata)
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T05:00:00Z"), ZoneId.of("Asia/Kolkata"));

    @BeforeEach
    void setUp() {
        service = new TheatreServiceImpl(repository, clock, new BigDecimal("200.00"), 8, 10, 5);
    }

    private TheatreBookingDTO validDto() {
        TheatreBookingDTO dto = new TheatreBookingDTO();
        dto.setCustomerName("Asha Rao");
        dto.setMovieName("Inception");
        dto.setShowDate(LocalDate.of(2026, 12, 5));
        dto.setShowTime("6:30 pm");
        dto.setSeatNumbers(Arrays.asList("a2", "A1"));
        dto.setUnitPrice(new BigDecimal("250"));
        return dto;
    }

    @Test
    void createBooking_calculatesTotalAndNormalisesData() {
        when(repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(anyString(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(repository.save(any(TheatreBooking.class))).thenAnswer(inv -> {
            TheatreBooking b = inv.getArgument(0);
            b.setBookingId(7);
            return b;
        });

        TheatreBookingDTO saved = service.createBooking(validDto());

        assertEquals(Integer.valueOf(7), saved.getBookingId());
        assertEquals(Integer.valueOf(2), saved.getSeatsBooked());
        assertEquals(new BigDecimal("500.00"), saved.getTotalAmount());
        assertEquals("06:30 PM", saved.getShowTime());
        assertEquals(Arrays.asList("A1", "A2"), saved.getSeatNumbers());
    }

    @Test
    void createBooking_usesDefaultUnitPriceWhenMissing() {
        when(repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(anyString(), any(), anyString()))
                .thenReturn(Collections.emptyList());
        when(repository.save(any(TheatreBooking.class))).thenAnswer(inv -> inv.getArgument(0));

        TheatreBookingDTO dto = validDto();
        dto.setUnitPrice(null);

        assertEquals(new BigDecimal("400.00"), service.createBooking(dto).getTotalAmount());
    }

    @Test
    void createBooking_rejectsPastDate() {
        TheatreBookingDTO dto = validDto();
        dto.setShowDate(LocalDate.of(2026, 11, 30));
        assertThrows(BusinessValidationException.class, () -> service.createBooking(dto));
    }

    @Test
    void createBooking_rejectsShowThatAlreadyPassedToday() {
        TheatreBookingDTO dto = validDto();
        dto.setShowDate(LocalDate.of(2026, 12, 1));
        dto.setShowTime("09:00 AM");
        assertThrows(BusinessValidationException.class, () -> service.createBooking(dto));
    }

    @Test
    void createBooking_rejectsBadShowTimeFormat() {
        TheatreBookingDTO dto = validDto();
        dto.setShowTime("25:99");
        assertThrows(BusinessValidationException.class, () -> service.createBooking(dto));
    }

    @Test
    void createBooking_rejectsSeatCountMismatch() {
        TheatreBookingDTO dto = validDto();
        dto.setSeatsBooked(3);
        assertThrows(BusinessValidationException.class, () -> service.createBooking(dto));
    }

    @Test
    void createBooking_rejectsSeatOutsideHall() {
        TheatreBookingDTO dto = validDto();
        dto.setSeatNumbers(Collections.singletonList("Z1"));
        assertThrows(BusinessValidationException.class, () -> service.createBooking(dto));
    }

    @Test
    void createBooking_rejectsAlreadyBookedSeat() {
        TheatreBooking existing = new TheatreBooking();
        existing.setBookingId(1);
        existing.setSeatNumbers("A1,B2");
        when(repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(anyString(), any(), anyString()))
                .thenReturn(Collections.singletonList(existing));

        BookingConflictException ex = assertThrows(BookingConflictException.class,
                () -> service.createBooking(validDto()));
        assertTrue(ex.getMessage().contains("A1"));
    }

    @Test
    void updateBooking_ignoresItsOwnSeatsWhenCheckingConflicts() {
        TheatreBooking existing = new TheatreBooking();
        existing.setBookingId(5);
        existing.setCustomerName("Asha Rao");
        existing.setMovieName("Inception");
        existing.setShowDate(LocalDate.of(2026, 12, 5));
        existing.setShowTime("06:30 PM");
        existing.setSeatNumbers("A1,A2");
        existing.setSeatsBooked(2);
        existing.setTotalAmount(new BigDecimal("500.00"));

        when(repository.findById(5)).thenReturn(Optional.of(existing));
        when(repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(anyString(), any(), anyString()))
                .thenReturn(Collections.singletonList(existing));
        when(repository.save(any(TheatreBooking.class))).thenAnswer(inv -> inv.getArgument(0));

        TheatreBookingDTO dto = validDto();
        dto.setSeatNumbers(Arrays.asList("A1", "A3", "A4"));

        TheatreBookingDTO updated = service.updateBooking(5, dto);

        assertEquals(Integer.valueOf(3), updated.getSeatsBooked());
        assertEquals(new BigDecimal("750.00"), updated.getTotalAmount());
    }

    @Test
    void getBookingById_throwsWhenMissing() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getBookingById(99));
    }

    @Test
    void deleteBooking_throwsWhenMissing() {
        when(repository.existsById(99)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteBooking(99));
    }

    @Test
    void reports_rejectBlankInput() {
        assertThrows(BusinessValidationException.class, () -> service.getBookingsByMovie("  "));
        assertThrows(BusinessValidationException.class, () -> service.getBookingsByCustomer(null));
        assertThrows(BusinessValidationException.class, () -> service.getBookingsByShowDate(null));
    }
}
