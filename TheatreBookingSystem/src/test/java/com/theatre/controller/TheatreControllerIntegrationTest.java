package com.theatre.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** End-to-end API tests (controller -> service -> JPA -> H2 in MySQL mode). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TheatreControllerIntegrationTest {

    private static final String BASE = "/api/v1/theatre-bookings";

    @Autowired
    private MockMvc mvc;

    private final String showDate = LocalDate.now().plusDays(10).toString();

    private String json(String customer, String movie, String time, String seats, String price) {
        return "{\"customerName\":\"" + customer + "\",\"movieName\":\"" + movie + "\",\"showDate\":\"" + showDate
                + "\",\"showTime\":\"" + time + "\",\"seatNumbers\":" + seats + ",\"unitPrice\":" + price + "}";
    }

    private ResultActions create(String body) throws Exception {
        return mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int createAndGetId(String body) throws Exception {
        String response = create(body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(response, "$.bookingId");
    }

    // ── Create ────────────────────────────────────────────────────────────────

    @Test
    void post_returns201_locationHeader_andCalculatedTotal() throws Exception {
        create(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\",\"A2\"]", "250"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.bookingId").exists())
                .andExpect(jsonPath("$.seatsBooked").value(2))
                .andExpect(jsonPath("$.totalAmount").value(500.0))
                .andExpect(jsonPath("$.seatNumbers[0]").value("A1"));
    }

    @Test
    void post_withZeroPrice_returns400_withFieldError() throws Exception {
        create(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.unitPrice").exists());
    }

    @Test
    void post_withBlankCustomer_returns400() throws Exception {
        create(json("", "Inception", "06:30 PM", "[\"A1\"]", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.customerName").exists());
    }

    @Test
    void post_withBadShowTime_returns400() throws Exception {
        create(json("Asha Rao", "Inception", "25:99", "[\"A1\"]", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.showTime").exists());
    }

    @Test
    void post_withPastDate_returns400() throws Exception {
        String body = json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "100")
                .replace(showDate, LocalDate.now().minusDays(1).toString());
        create(body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Show date cannot be in the past"));
    }

    @Test
    void post_withSeatCountMismatch_returns400() throws Exception {
        String body = json("Asha Rao", "Inception", "06:30 PM", "[\"A1\",\"A2\"]", "100")
                .replace("\"seatNumbers\"", "\"seatsBooked\":3,\"seatNumbers\"");
        create(body).andExpect(status().isBadRequest());
    }

    @Test
    void post_withMalformedJson_returns400() throws Exception {
        create("{ not json").andExpect(status().isBadRequest());
    }

    @Test
    void post_sameSeatTwice_returns409() throws Exception {
        createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\",\"A2\"]", "250"));
        create(json("Ravi K", "inception", "06:30 PM", "[\"A2\",\"A3\"]", "250"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void post_sameSeatDifferentShowTime_isAllowed() throws Exception {
        createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "250"));
        create(json("Ravi K", "Inception", "09:15 PM", "[\"A1\"]", "250")).andExpect(status().isCreated());
    }

    // ── Read / update / delete ────────────────────────────────────────────────

    @Test
    void get_unknownId_returns404() throws Exception {
        mvc.perform(get(BASE + "/9999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void get_nonNumericId_returns400() throws Exception {
        mvc.perform(get(BASE + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void getAll_andGetById_return200() throws Exception {
        int id = createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "250"));
        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(BASE + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Asha Rao"));
    }

    @Test
    void put_updatesBooking_andKeepsOwnSeats() throws Exception {
        int id = createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\",\"A2\"]", "250"));
        mvc.perform(put(BASE + "/" + id).contentType(MediaType.APPLICATION_JSON)
                .content(json("Asha R", "Inception", "06:30 PM", "[\"A1\",\"A2\",\"A3\"]", "300")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName").value("Asha R"))
                .andExpect(jsonPath("$.seatsBooked").value(3))
                .andExpect(jsonPath("$.totalAmount").value(900.0));
    }

    @Test
    void put_unknownId_returns404() throws Exception {
        mvc.perform(put(BASE + "/9999").contentType(MediaType.APPLICATION_JSON)
                .content(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "250")))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_returns204_thenGetReturns404() throws Exception {
        int id = createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "250"));
        mvc.perform(delete(BASE + "/" + id)).andExpect(status().isNoContent());
        mvc.perform(get(BASE + "/" + id)).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/" + id)).andExpect(status().isNotFound());
    }

    // ── Reports ───────────────────────────────────────────────────────────────

    @Test
    void reports_byDate_byMovie_byCustomer() throws Exception {
        createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\"]", "250"));
        createAndGetId(json("Ravi K", "Interstellar", "06:30 PM", "[\"B1\"]", "250"));

        mvc.perform(get(BASE + "/reports/date").param("showDate", showDate))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(BASE + "/reports/movie").param("movieName", "INCEPTION"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(BASE + "/reports/customer").param("customerName", "ravi k"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].movieName").value("Interstellar"));
    }

    @Test
    void reports_withMissingOrInvalidParams_return400() throws Exception {
        mvc.perform(get(BASE + "/reports/date")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/reports/date").param("showDate", "not-a-date")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/reports/movie").param("movieName", " ")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/reports/customer")).andExpect(status().isBadRequest());
    }

    // ── Seat map helpers ──────────────────────────────────────────────────────

    @Test
    void bookedSeats_listsSeatsForTheShow_andHonoursExcludeId() throws Exception {
        int id = createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"B2\",\"A1\"]", "250"));

        mvc.perform(get(BASE + "/seats/booked").param("movieName", "Inception")
                .param("showDate", showDate).param("showTime", "06:30 PM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("A1"))
                .andExpect(jsonPath("$[1]").value("B2"));

        mvc.perform(get(BASE + "/seats/booked").param("movieName", "Inception")
                .param("showDate", showDate).param("showTime", "06:30 PM").param("excludeId", String.valueOf(id)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void summary_hall_andMovies_endpointsWork() throws Exception {
        createAndGetId(json("Asha Rao", "Inception", "06:30 PM", "[\"A1\",\"A2\"]", "250"));
        mvc.perform(get(BASE + "/reports/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(1))
                .andExpect(jsonPath("$.totalSeats").value(2))
                .andExpect(jsonPath("$.totalRevenue").value(500.0));
        mvc.perform(get(BASE + "/hall")).andExpect(status().isOk())
                .andExpect(jsonPath("$.rowLabels.length()").value(8))
                .andExpect(jsonPath("$.seatsPerRow").value(10));
        mvc.perform(get(BASE + "/movies")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Inception"));
    }
}
