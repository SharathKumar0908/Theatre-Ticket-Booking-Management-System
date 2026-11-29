package com.aiet.theatre.service;

import com.aiet.theatre.dto.TheatreBookingDTO;
import com.aiet.theatre.entity.TheatreBooking;
import com.aiet.theatre.exception.ResourceNotFoundException;
import com.aiet.theatre.repository.TheatreRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class TheatreServiceImpl implements TheatreService {

    private static final Logger log = LoggerFactory.getLogger(TheatreServiceImpl.class);

    private final TheatreRepository theatreRepository;

    @Value("${theatre.ticket.unit-price:150.00}")
    private BigDecimal unitPrice;

    public TheatreServiceImpl(TheatreRepository theatreRepository) {
        this.theatreRepository = theatreRepository;
    }

    @Override
    public TheatreBookingDTO addBooking(TheatreBookingDTO request) {
        validateBusinessRules(request);
        TheatreBooking booking = new TheatreBooking();
        copyRequestToEntity(request, booking);
        booking.setTotalAmount(calculateTotalAmount(request.getSeatsBooked()));
        TheatreBooking saved = theatreRepository.save(booking);
        log.info("Created theatre booking with ID {}", saved.getBookingID());
        return toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> displayBookings() {
        return theatreRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TheatreBookingDTO getBookingById(Integer id) {
        return toDTO(findBooking(id));
    }

    @Override
    public TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO request) {
        validateBusinessRules(request);
        TheatreBooking booking = findBooking(id);
        copyRequestToEntity(request, booking);
        booking.setTotalAmount(calculateTotalAmount(request.getSeatsBooked()));
        TheatreBooking updated = theatreRepository.save(booking);
        log.info("Updated theatre booking with ID {}", id);
        return toDTO(updated);
    }

    @Override
    public void cancelBooking(Integer id) {
        TheatreBooking booking = findBooking(id);
        theatreRepository.delete(booking);
        log.info("Cancelled theatre booking with ID {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByDate(LocalDate showDate) {
        return theatreRepository.findByShowDate(showDate).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByMovie(String movieName) {
        return theatreRepository.findByMovieNameIgnoreCase(movieName).stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByCustomer(String customerName) {
        return theatreRepository.findByCustomerNameIgnoreCase(customerName).stream().map(this::toDTO).toList();
    }

    private TheatreBooking findBooking(Integer id) {
        return theatreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + id));
    }

    private void validateBusinessRules(TheatreBookingDTO request) {
        if (request.getSeatsBooked() == null || request.getSeatsBooked() <= 0) {
            throw new IllegalArgumentException("Seats booked must be greater than zero");
        }
        String time = request.getShowTime();
        if (time == null || !time.matches("^(0[1-9]|1[0-2]):[0-5][0-9]\\s?(AM|PM|am|pm)$|^([01]?[0-9]|2[0-3]):[0-5][0-9]$")) {
            throw new IllegalArgumentException("Show time must be HH:mm or hh:mm AM/PM");
        }
        if (request.getShowDate() == null) {
            throw new IllegalArgumentException("Show date is required");
        }
    }

    private BigDecimal calculateTotalAmount(Integer seatsBooked) {
        return unitPrice.multiply(BigDecimal.valueOf(seatsBooked))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void copyRequestToEntity(TheatreBookingDTO request, TheatreBooking booking) {
        booking.setCustomerName(request.getCustomerName().trim());
        booking.setMovieName(request.getMovieName().trim());
        booking.setShowDate(request.getShowDate());
        booking.setShowTime(request.getShowTime().trim());
        booking.setSeatsBooked(request.getSeatsBooked());
    }

    private TheatreBookingDTO toDTO(TheatreBooking booking) {
        return new TheatreBookingDTO(
                booking.getBookingID(), booking.getCustomerName(), booking.getMovieName(),
                booking.getShowDate(), booking.getShowTime(), booking.getSeatsBooked(),
                booking.getTotalAmount());
    }
}
