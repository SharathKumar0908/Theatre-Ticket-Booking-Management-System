package com.theatre.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import com.theatre.dto.TheatreBookingDTO;
import com.theatre.entity.TheatreBooking;

/** Converts between the JPA entity and the API payload. */
public final class TheatreBookingMapper {

    private TheatreBookingMapper() {
    }

    public static TheatreBookingDTO toDto(TheatreBooking b) {
        TheatreBookingDTO dto = new TheatreBookingDTO();
        dto.setBookingId(b.getBookingId());
        dto.setCustomerName(b.getCustomerName());
        dto.setMovieName(b.getMovieName());
        dto.setShowDate(b.getShowDate());
        dto.setShowTime(b.getShowTime());
        dto.setSeatsBooked(b.getSeatsBooked());
        dto.setSeatNumbers(splitSeats(b.getSeatNumbers()));
        dto.setTotalAmount(b.getTotalAmount());

        BigDecimal unit = b.getUnitPrice();
        if (unit == null && b.getTotalAmount() != null && b.getSeatsBooked() != null && b.getSeatsBooked() > 0) {
            unit = b.getTotalAmount().divide(BigDecimal.valueOf(b.getSeatsBooked()), 2, RoundingMode.HALF_UP);
        }
        dto.setUnitPrice(unit);
        return dto;
    }

    public static List<String> splitSeats(String csv) {
        List<String> seats = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) {
            return seats;
        }
        for (String s : csv.split(",")) {
            if (!s.trim().isEmpty()) {
                seats.add(s.trim());
            }
        }
        return seats;
    }
}
