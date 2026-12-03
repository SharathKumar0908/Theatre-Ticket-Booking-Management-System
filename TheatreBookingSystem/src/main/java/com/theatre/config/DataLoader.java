package com.theatre.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.theatre.entity.TheatreBooking;
import com.theatre.repository.TheatreRepository;

/** Inserts demo bookings on the very first start (table empty). Disable with theatre.seed-data=false. */
@Component
@ConditionalOnProperty(name = "theatre.seed-data", havingValue = "true")
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final TheatreRepository repository;

    public DataLoader(TheatreRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        repository.saveAll(Arrays.asList(
                booking("Aarav Sharma", "Interstellar", today.plusDays(1), "06:30 PM", "D4,D5,D6", "250.00"),
                booking("Diya Nair", "Inception", today.plusDays(1), "09:15 PM", "F7,F8", "220.00"),
                booking("Rohan Das", "Interstellar", today.plusDays(1), "06:30 PM", "E5,E6", "250.00"),
                booking("Sneha Hegde", "Oppenheimer", today.plusDays(2), "01:30 PM", "B3,B4,B5,B6", "300.00"),
                booking("Aarav Sharma", "Dune: Part Two", today.plusDays(3), "04:45 PM", "G1,G2", "200.00"),
                booking("Meera Iyer", "Inception", today.plusDays(2), "10:00 AM", "C9", "150.00")));
        log.info("Seeded {} demo bookings", repository.count());
    }

    private TheatreBooking booking(String customer, String movie, LocalDate date, String time,
                                   String seats, String unitPrice) {
        BigDecimal unit = new BigDecimal(unitPrice);
        int count = seats.split(",").length;
        TheatreBooking b = new TheatreBooking();
        b.setCustomerName(customer);
        b.setMovieName(movie);
        b.setShowDate(date);
        b.setShowTime(time);
        b.setSeatNumbers(seats);
        b.setSeatsBooked(count);
        b.setUnitPrice(unit);
        b.setTotalAmount(unit.multiply(BigDecimal.valueOf(count)));
        return b;
    }
}
