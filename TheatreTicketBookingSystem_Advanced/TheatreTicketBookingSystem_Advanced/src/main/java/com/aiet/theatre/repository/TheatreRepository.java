package com.aiet.theatre.repository;

import com.aiet.theatre.entity.TheatreBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface TheatreRepository extends JpaRepository<TheatreBooking, Integer> {

    // Exact custom query signatures required by the assignment specification.
    List<TheatreBooking> findByShowDate(LocalDate showDate);

    List<TheatreBooking> findByMovieNameIgnoreCase(String movieName);

    List<TheatreBooking> findByCustomerNameIgnoreCase(String customerName);
}
