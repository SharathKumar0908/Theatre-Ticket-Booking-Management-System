package com.theatre.dto;

import java.math.BigDecimal;

/** Dashboard figures: totals across all bookings. */
public class BookingSummaryDTO {

    private final long totalBookings;
    private final long totalSeats;
    private final BigDecimal totalRevenue;

    public BookingSummaryDTO(long totalBookings, long totalSeats, BigDecimal totalRevenue) {
        this.totalBookings = totalBookings;
        this.totalSeats = totalSeats;
        this.totalRevenue = totalRevenue;
    }

    public long getTotalBookings() { return totalBookings; }
    public long getTotalSeats() { return totalSeats; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
}
