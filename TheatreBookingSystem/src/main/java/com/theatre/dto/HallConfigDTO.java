package com.theatre.dto;

import java.math.BigDecimal;
import java.util.List;

/** Hall layout the frontend uses to draw the seat map. */
public class HallConfigDTO {

    private final List<String> rowLabels;
    private final int seatsPerRow;
    private final int aisleAfter;
    private final int maxSeatsPerBooking;
    private final BigDecimal defaultUnitPrice;

    public HallConfigDTO(List<String> rowLabels, int seatsPerRow, int aisleAfter,
                         int maxSeatsPerBooking, BigDecimal defaultUnitPrice) {
        this.rowLabels = rowLabels;
        this.seatsPerRow = seatsPerRow;
        this.aisleAfter = aisleAfter;
        this.maxSeatsPerBooking = maxSeatsPerBooking;
        this.defaultUnitPrice = defaultUnitPrice;
    }

    public List<String> getRowLabels() { return rowLabels; }
    public int getSeatsPerRow() { return seatsPerRow; }
    public int getAisleAfter() { return aisleAfter; }
    public int getMaxSeatsPerBooking() { return maxSeatsPerBooking; }
    public BigDecimal getDefaultUnitPrice() { return defaultUnitPrice; }
}
