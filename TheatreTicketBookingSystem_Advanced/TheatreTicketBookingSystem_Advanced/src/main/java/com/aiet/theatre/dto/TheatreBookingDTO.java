package com.aiet.theatre.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class TheatreBookingDTO {

    private Integer bookingID;

    @NotBlank(message = "Customer name is required")
    @Size(max = 100, message = "Customer name must not exceed 100 characters")
    private String customerName;

    @NotBlank(message = "Movie name is required")
    @Size(max = 100, message = "Movie name must not exceed 100 characters")
    private String movieName;

    @NotNull(message = "Show date is required")
    private LocalDate showDate;

    @NotBlank(message = "Show time is required")
    @Pattern(regexp = "^(0[1-9]|1[0-2]):[0-5][0-9]\\\\s?(AM|PM|am|pm)$|^([01]?[0-9]|2[0-3]):[0-5][0-9]$",
             message = "Show time must be HH:mm or hh:mm AM/PM")
    @Size(max = 20, message = "Show time must not exceed 20 characters")
    private String showTime;

    @NotNull(message = "Seats booked is required")
    @Min(value = 1, message = "At least one seat must be booked")
    private Integer seatsBooked;

    // Returned in the response. The service calculates this value; clients must not set it.
    private BigDecimal totalAmount;

    public TheatreBookingDTO() {}

    public TheatreBookingDTO(Integer bookingID, String customerName, String movieName,
                             LocalDate showDate, String showTime, Integer seatsBooked,
                             BigDecimal totalAmount) {
        this.bookingID = bookingID;
        this.customerName = customerName;
        this.movieName = movieName;
        this.showDate = showDate;
        this.showTime = showTime;
        this.seatsBooked = seatsBooked;
        this.totalAmount = totalAmount;
    }

    public Integer getBookingID() { return bookingID; }
    public void setBookingID(Integer bookingID) { this.bookingID = bookingID; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getMovieName() { return movieName; }
    public void setMovieName(String movieName) { this.movieName = movieName; }
    public LocalDate getShowDate() { return showDate; }
    public void setShowDate(LocalDate showDate) { this.showDate = showDate; }
    public String getShowTime() { return showTime; }
    public void setShowTime(String showTime) { this.showTime = showTime; }
    public Integer getSeatsBooked() { return seatsBooked; }
    public void setSeatsBooked(Integer seatsBooked) { this.seatsBooked = seatsBooked; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
}
