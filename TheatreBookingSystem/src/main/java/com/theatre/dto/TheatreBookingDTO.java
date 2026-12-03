package com.theatre.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.theatre.util.ShowTimeUtil;

/** Request / response payload for a theatre booking. */
public class TheatreBookingDTO {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer bookingId;

    @NotBlank(message = "Customer name is required")
    @Size(min = 2, max = 100, message = "Customer name must be 2 to 100 characters")
    @Pattern(regexp = "^[\\p{L}][\\p{L} .'-]*$",
            message = "Customer name may contain only letters, spaces and . ' -")
    private String customerName;

    @NotBlank(message = "Movie name is required")
    @Size(max = 100, message = "Movie name must be at most 100 characters")
    private String movieName;

    @NotNull(message = "Show date is required")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate showDate;

    @NotBlank(message = "Show time is required")
    @Pattern(regexp = ShowTimeUtil.PATTERN, message = "Show time must be in hh:mm AM/PM format, e.g. 06:30 PM")
    private String showTime;

    /** Optional when seatNumbers is supplied (it is then derived from the seat list). */
    @Min(value = 1, message = "Seats booked must be at least 1")
    @Max(value = 10, message = "You can book at most 10 seats at once")
    private Integer seatsBooked;

    @Size(max = 10, message = "You can book at most 10 seats at once")
    private List<@Pattern(regexp = "(?i)^[A-Z][0-9]{1,2}$", message = "Seat labels look like A1, B12") String> seatNumbers
            = new ArrayList<>();

    /** Price per ticket. Optional - the configured default is used when omitted. */
    @DecimalMin(value = "0.01", message = "Unit price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Unit price allows up to 8 digits and 2 decimals")
    private BigDecimal unitPrice;

    /** Always calculated by the server: SeatsBooked x UnitPrice. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private BigDecimal totalAmount;

    public TheatreBookingDTO() {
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

    public List<String> getSeatNumbers() { return seatNumbers; }
    public void setSeatNumbers(List<String> seatNumbers) { this.seatNumbers = seatNumbers; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
}
