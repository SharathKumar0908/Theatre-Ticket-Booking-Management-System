package com.theatre.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import com.theatre.util.ShowTimeUtil;

/** Maps the TheatreBookings table. */
@Entity
@Table(name = "TheatreBookings")
public class TheatreBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BookingID")
    private Integer bookingId;

    @NotBlank(message = "Customer name is required")
    @Size(max = 100, message = "Customer name must be at most 100 characters")
    @Column(name = "CustomerName", nullable = false, length = 100)
    private String customerName;

    @NotBlank(message = "Movie name is required")
    @Size(max = 100, message = "Movie name must be at most 100 characters")
    @Column(name = "MovieName", nullable = false, length = 100)
    private String movieName;

    @NotNull(message = "Show date is required")
    @Column(name = "ShowDate", nullable = false)
    private LocalDate showDate;

    @NotBlank(message = "Show time is required")
    @Size(max = 20)
    @Pattern(regexp = ShowTimeUtil.PATTERN, message = "Show time must be in hh:mm AM/PM format, e.g. 06:30 PM")
    @Column(name = "ShowTime", nullable = false, length = 20)
    private String showTime;

    @NotNull(message = "Seats booked is required")
    @Min(value = 1, message = "At least one seat must be booked")
    @Column(name = "SeatsBooked", nullable = false)
    private Integer seatsBooked;

    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Total amount must be greater than 0")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "TotalAmount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** Comma separated seat labels, e.g. "D4,D5,D6" (extra column for the seat map). */
    @Size(max = 255)
    @Column(name = "SeatNumbers", length = 255)
    private String seatNumbers;

    /** Price per ticket used to compute TotalAmount (extra column). */
    @Column(name = "UnitPrice", precision = 10, scale = 2)
    private BigDecimal unitPrice;

    public TheatreBooking() {
    }

    public Integer getBookingId() { return bookingId; }
    public void setBookingId(Integer bookingId) { this.bookingId = bookingId; }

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

    public String getSeatNumbers() { return seatNumbers; }
    public void setSeatNumbers(String seatNumbers) { this.seatNumbers = seatNumbers; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}
