package com.skyelite.backend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.skyelite.backend.entity.Aircraft;
import com.skyelite.backend.entity.Flight;
import com.skyelite.backend.repository.AircraftRepository;
import com.skyelite.backend.repository.FlightRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * What a booking costs, and which flights may be booked at all. The amount a passenger pays has to
 * come from the flight's published fare, never from the request body.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingFareTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AircraftRepository aircraftRepository;

    @Autowired
    private FlightRepository flightRepository;

    private UUID aFlight(Flight.FlightStatus status, LocalDateTime departure,
            BigDecimal economy, BigDecimal business) {
        Aircraft aircraft = new Aircraft();
        aircraft.setTailNumber("FARE-" + UUID.randomUUID().toString().substring(0, 8));
        aircraft.setModel("Gulfstream G650");
        aircraft.setPassengerCapacity(14);
        aircraft.setRangeNauticalMiles(7000);
        aircraft.setHourlyRate(new BigDecimal("9000.00"));
        aircraft.setStatus(Aircraft.AircraftStatus.AVAILABLE);
        aircraftRepository.save(aircraft);

        Flight flight = new Flight();
        flight.setAircraft(aircraft);
        flight.setDepartureAirportIata("CAI");
        flight.setArrivalAirportIata("LXR");
        flight.setScheduledDeparture(departure);
        flight.setScheduledArrival(departure.plusHours(1));
        flight.setFlightType(Flight.FlightType.CHARTER);
        flight.setStopsCount(0);
        flight.setEconomyPrice(economy);
        flight.setBusinessPrice(business);
        flight.setStatus(status);
        return flightRepository.save(flight).getId();
    }

    private String aPassengerToken(String email) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Fare","lastName":"Check","email":"%s","password":"secret123"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private MvcResult book(String token, String body) throws Exception {
        return mockMvc.perform(post("/api/v1/bookings")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }

    @Test
    void theServerChargesTheFlightsFareNotTheClientsNumber() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), new BigDecimal("41000.00"));
        String token = aPassengerToken("fare-cheap@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"ECONOMY","totalAmount":100.0}
                """.formatted(flightId));

        assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        Number amount = JsonPath.read(result.getResponse().getContentAsString(), "$.totalAmount");
        assertEquals(0, new BigDecimal(amount.toString()).compareTo(new BigDecimal("25000.00")),
                "booking should cost the flight's economy fare, not the number the caller sent: " + amount);
    }

    @Test
    void aBusinessBookingIsChargedTheBusinessFare() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), new BigDecimal("41000.00"));
        String token = aPassengerToken("fare-business@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"BUSINESS","totalAmount":100.0}
                """.formatted(flightId));

        assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        Number amount = JsonPath.read(result.getResponse().getContentAsString(), "$.totalAmount");
        assertEquals(0, new BigDecimal(amount.toString()).compareTo(new BigDecimal("41000.00")), amount.toString());
    }

    @Test
    void aCabinClassTheFlightDoesNotPriceIsRejected() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), null);
        String token = aPassengerToken("fare-nocabin@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"BUSINESS","totalAmount":100.0}
                """.formatted(flightId));

        assertEquals(400, result.getResponse().getStatus(), result.getResponse().getContentAsString());
    }

    @Test
    void anUnknownCabinClassIsRejected() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), new BigDecimal("41000.00"));
        String token = aPassengerToken("fare-unknown@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"PRESIDENTIAL","totalAmount":100.0}
                """.formatted(flightId));

        assertEquals(400, result.getResponse().getStatus(), result.getResponse().getContentAsString());
    }

    @Test
    void aCancelledFlightCannotBeBooked() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.CANCELLED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), null);
        String token = aPassengerToken("fare-cancelled@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"ECONOMY","totalAmount":25000.0}
                """.formatted(flightId));

        assertEquals(400, result.getResponse().getStatus(), result.getResponse().getContentAsString());
    }

    @Test
    void aFlightThatAlreadyDepartedCannotBeBooked() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().minusDays(1),
                new BigDecimal("25000.00"), null);
        String token = aPassengerToken("fare-past@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","cabinClass":"ECONOMY","totalAmount":25000.0}
                """.formatted(flightId));

        assertEquals(400, result.getResponse().getStatus(), result.getResponse().getContentAsString());
    }

    @Test
    void aBookingWithoutACabinClassIsAnEconomyBooking() throws Exception {
        UUID flightId = aFlight(Flight.FlightStatus.SCHEDULED, LocalDateTime.now().plusDays(3),
                new BigDecimal("25000.00"), null);
        String token = aPassengerToken("fare-default@skyelite.test");

        MvcResult result = book(token, """
                {"flightId":"%s","totalAmount":25000.0}
                """.formatted(flightId));

        assertEquals(201, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        String body = result.getResponse().getContentAsString();
        assertTrue("ECONOMY".equals(JsonPath.read(body, "$.cabinClass")), body);
    }
}
