package com.theatre.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.theatre.entity.TheatreBooking;

@Repository
public interface TheatreRepository extends JpaRepository<TheatreBooking, Integer> {

    // ── Report queries required by the specification ──────────────────────────
    List<TheatreBooking> findByShowDate(LocalDate showDate);

    List<TheatreBooking> findByMovieNameIgnoreCase(String movieName);

    List<TheatreBooking> findByCustomerNameIgnoreCase(String customerName);

    // ── Extra queries (seat availability / dashboard) ─────────────────────────
    List<TheatreBooking> findByMovieNameIgnoreCaseAndShowDateAndShowTime(
            String movieName, LocalDate showDate, String showTime);

    @Query("select distinct b.movieName from TheatreBooking b order by b.movieName")
    List<String> findDistinctMovieNames();

    @Query("select sum(b.seatsBooked) from TheatreBooking b")
    Long sumSeatsBooked();

    @Query("select sum(b.totalAmount) from TheatreBooking b")
    BigDecimal sumTotalAmount();
}
