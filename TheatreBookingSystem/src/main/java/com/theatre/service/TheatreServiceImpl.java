package com.theatre.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.theatre.dto.BookingSummaryDTO;
import com.theatre.dto.HallConfigDTO;
import com.theatre.dto.TheatreBookingDTO;
import com.theatre.entity.TheatreBooking;
import com.theatre.exception.BookingConflictException;
import com.theatre.exception.BusinessValidationException;
import com.theatre.exception.ResourceNotFoundException;
import com.theatre.mapper.TheatreBookingMapper;
import com.theatre.repository.TheatreRepository;
import com.theatre.util.ShowTimeUtil;

/**
 * Business rules:
 *  - customer / movie must not be blank, seats booked > 0 (max 10 per booking)
 *  - show time must match hh:mm AM/PM, show must not be in the past
 *  - TotalAmount = SeatsBooked x UnitPrice
 *  - a seat cannot be sold twice for the same movie + date + time (HTTP 409)
 */
@Service
@Transactional
public class TheatreServiceImpl implements TheatreService {

    static final int MAX_SEATS_PER_BOOKING = 10;

    private static final java.util.regex.Pattern SEAT_FORMAT = java.util.regex.Pattern.compile("^[A-Z][0-9]{1,2}$");

    private static final Comparator<String> SEAT_ORDER = Comparator
            .<String, Character>comparing(s -> s.charAt(0))
            .thenComparingInt(s -> Integer.parseInt(s.substring(1)));

    private static final Comparator<TheatreBookingDTO> NEWEST_FIRST =
            Comparator.comparing(TheatreBookingDTO::getBookingId).reversed();

    private final TheatreRepository repository;
    private final Clock clock;
    private final BigDecimal defaultUnitPrice;
    private final int rows;
    private final int seatsPerRow;
    private final int aisleAfter;

    public TheatreServiceImpl(TheatreRepository repository,
                              Clock clock,
                              @Value("${theatre.default-unit-price:200.00}") BigDecimal defaultUnitPrice,
                              @Value("${theatre.hall.rows:8}") int rows,
                              @Value("${theatre.hall.seats-per-row:10}") int seatsPerRow,
                              @Value("${theatre.hall.aisle-after:5}") int aisleAfter) {
        this.repository = repository;
        this.clock = clock;
        this.defaultUnitPrice = defaultUnitPrice;
        this.rows = Math.max(1, Math.min(rows, 26));
        this.seatsPerRow = Math.max(1, Math.min(seatsPerRow, 99));
        this.aisleAfter = aisleAfter;
    }

    // ───────────────────────────── CRUD ─────────────────────────────────────

    @Override
    public TheatreBookingDTO createBooking(TheatreBookingDTO dto) {
        TheatreBooking booking = new TheatreBooking();
        applyAndValidate(booking, dto, false);
        return TheatreBookingMapper.toDto(repository.save(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getAllBookings() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "bookingId")).stream()
                .map(TheatreBookingMapper::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TheatreBookingDTO getBookingById(Integer id) {
        return TheatreBookingMapper.toDto(findOrThrow(id));
    }

    @Override
    public TheatreBookingDTO updateBooking(Integer id, TheatreBookingDTO dto) {
        TheatreBooking existing = findOrThrow(id);
        applyAndValidate(existing, dto, true);
        return TheatreBookingMapper.toDto(repository.save(existing));
    }

    @Override
    public void deleteBooking(Integer id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Booking with ID " + id + " was not found");
        }
        repository.deleteById(id);
    }

    // ───────────────────────────── Reports ──────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByShowDate(LocalDate showDate) {
        if (showDate == null) {
            throw new BusinessValidationException("Show date is required");
        }
        return toSortedDtos(repository.findByShowDate(showDate));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByMovie(String movieName) {
        return toSortedDtos(repository.findByMovieNameIgnoreCase(requireText(movieName, "Movie name")));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TheatreBookingDTO> getBookingsByCustomer(String customerName) {
        return toSortedDtos(repository.findByCustomerNameIgnoreCase(requireText(customerName, "Customer name")));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingSummaryDTO getSummary() {
        Long seats = repository.sumSeatsBooked();
        BigDecimal revenue = repository.sumTotalAmount();
        return new BookingSummaryDTO(
                repository.count(),
                seats == null ? 0L : seats,
                revenue == null ? BigDecimal.ZERO.setScale(2) : revenue);
    }

    // ───────────────────────────── Seat map support ─────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<String> getBookedSeats(String movieName, LocalDate showDate, String showTime, Integer excludeBookingId) {
        String movie = requireText(movieName, "Movie name");
        if (showDate == null) {
            throw new BusinessValidationException("Show date is required");
        }
        String time = normaliseTime(showTime);
        List<String> seats = new ArrayList<>(bookedSeatSet(movie, showDate, time, excludeBookingId));
        seats.sort(SEAT_ORDER);
        return seats;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getMovieNames() {
        return repository.findDistinctMovieNames();
    }

    @Override
    public HallConfigDTO getHallConfig() {
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            labels.add(String.valueOf((char) ('A' + i)));
        }
        return new HallConfigDTO(labels, seatsPerRow, aisleAfter, MAX_SEATS_PER_BOOKING,
                defaultUnitPrice.setScale(2, RoundingMode.HALF_UP));
    }

    // ───────────────────────────── Internals ────────────────────────────────

    /** Validates the request against every business rule and copies it onto the entity (only when all pass). */
    private void applyAndValidate(TheatreBooking target, TheatreBookingDTO dto, boolean isUpdate) {
        String customer = requireText(dto.getCustomerName(), "Customer name");
        String movie = requireText(dto.getMovieName(), "Movie name");
        if (dto.getShowDate() == null) {
            throw new BusinessValidationException("Show date is required");
        }
        LocalDate date = dto.getShowDate();
        String time = normaliseTime(dto.getShowTime());

        // Editing an old booking is allowed as long as its schedule is not changed.
        boolean scheduleUnchanged = isUpdate && date.equals(target.getShowDate()) && time.equals(target.getShowTime());
        if (!scheduleUnchanged) {
            validateShowNotInPast(date, time);
        }

        List<String> seats = normaliseSeats(dto.getSeatNumbers());
        int seatCount = resolveSeatCount(dto.getSeatsBooked(), seats);

        if (!seats.isEmpty()) {
            validateSeatsExist(seats);
            Integer excludeId = isUpdate ? target.getBookingId() : null;
            List<String> clashes = seats.stream()
                    .filter(bookedSeatSet(movie, date, time, excludeId)::contains)
                    .collect(Collectors.toList());
            if (!clashes.isEmpty()) {
                throw new BookingConflictException("Seat(s) " + String.join(", ", clashes)
                        + " already booked for " + movie + " on " + date + " at " + time);
            }
        }

        BigDecimal unitPrice = dto.getUnitPrice() != null ? dto.getUnitPrice() : defaultUnitPrice;
        if (unitPrice.signum() <= 0) {
            throw new BusinessValidationException("Unit price must be greater than 0");
        }
        unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(seatCount)).setScale(2, RoundingMode.HALF_UP);

        target.setCustomerName(customer);
        target.setMovieName(movie);
        target.setShowDate(date);
        target.setShowTime(time);
        target.setSeatsBooked(seatCount);
        target.setSeatNumbers(seats.isEmpty() ? null : String.join(",", seats));
        target.setUnitPrice(unitPrice);
        target.setTotalAmount(total);
    }

    private void validateShowNotInPast(LocalDate date, String time) {
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new BusinessValidationException("Show date cannot be in the past");
        }
        if (date.equals(today) && ShowTimeUtil.toLocalTime(time).isBefore(LocalTime.now(clock))) {
            throw new BusinessValidationException("This show has already started or finished today");
        }
    }

    private int resolveSeatCount(Integer requested, List<String> seats) {
        int count;
        if (!seats.isEmpty()) {
            if (requested != null && requested != seats.size()) {
                throw new BusinessValidationException("Seats booked (" + requested
                        + ") does not match the number of selected seats (" + seats.size() + ")");
            }
            count = seats.size();
        } else {
            if (requested == null) {
                throw new BusinessValidationException("Provide seatsBooked or at least one seat number");
            }
            count = requested;
        }
        if (count < 1) {
            throw new BusinessValidationException("Seats booked must be greater than 0");
        }
        if (count > MAX_SEATS_PER_BOOKING) {
            throw new BusinessValidationException("You can book at most " + MAX_SEATS_PER_BOOKING + " seats at once");
        }
        return count;
    }

    private List<String> normaliseSeats(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return new ArrayList<>();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String s : raw) {
            if (s == null || s.trim().isEmpty()) {
                throw new BusinessValidationException("Seat numbers cannot be blank");
            }
            String seat = s.trim().toUpperCase(Locale.ROOT);
            if (!SEAT_FORMAT.matcher(seat).matches()) {
                throw new BusinessValidationException("Invalid seat label '" + s + "' (expected e.g. A1)");
            }
            if (!unique.add(seat)) {
                throw new BusinessValidationException("Seat " + seat + " is selected more than once");
            }
        }
        List<String> sorted = new ArrayList<>(unique);
        sorted.sort(SEAT_ORDER);
        return sorted;
    }

    private void validateSeatsExist(List<String> seats) {
        for (String seat : seats) {
            int row = seat.charAt(0) - 'A';
            int number = Integer.parseInt(seat.substring(1));
            if (row >= rows || number < 1 || number > seatsPerRow) {
                throw new BusinessValidationException("Seat " + seat + " does not exist (rows A-"
                        + (char) ('A' + rows - 1) + ", seats 1-" + seatsPerRow + ")");
            }
        }
    }

    private Set<String> bookedSeatSet(String movie, LocalDate date, String time, Integer excludeId) {
        Set<String> taken = new HashSet<>();
        for (TheatreBooking b : repository.findByMovieNameIgnoreCaseAndShowDateAndShowTime(movie, date, time)) {
            if (excludeId != null && excludeId.equals(b.getBookingId())) {
                continue;
            }
            taken.addAll(TheatreBookingMapper.splitSeats(b.getSeatNumbers()));
        }
        return taken;
    }

    private String normaliseTime(String showTime) {
        try {
            return ShowTimeUtil.normalize(showTime);
        } catch (IllegalArgumentException ex) {
            throw new BusinessValidationException(ex.getMessage());
        }
    }

    private String requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessValidationException(label + " is required");
        }
        return value.trim();
    }

    private TheatreBooking findOrThrow(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking with ID " + id + " was not found"));
    }

    private List<TheatreBookingDTO> toSortedDtos(List<TheatreBooking> list) {
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().map(TheatreBookingMapper::toDto).sorted(NEWEST_FIRST).collect(Collectors.toList());
    }
}
