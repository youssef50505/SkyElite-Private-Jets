package com.skyelite.backend.mapper;

import com.skyelite.backend.dto.response.AircraftResponse;
import com.skyelite.backend.entity.Aircraft;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class AircraftMapperTest {

    @Autowired
    private AircraftMapper mapper;

    @Test
    void entityMapsToResponseIncludingTheRenamedAirportField() {
        Aircraft aircraft = new Aircraft();
        aircraft.setId(UUID.randomUUID());
        aircraft.setTailNumber("SU-SKY");
        aircraft.setModel("Gulfstream G650");
        aircraft.setPassengerCapacity(14);
        aircraft.setRangeNauticalMiles(7000);
        aircraft.setHourlyRate(new BigDecimal("9500.00"));
        aircraft.setCurrentAirportIata("CAI");
        aircraft.setStatus(Aircraft.AircraftStatus.AVAILABLE);

        AircraftResponse response = mapper.toResponse(aircraft);

        assertEquals(aircraft.getId(), response.id());
        assertEquals("SU-SKY", response.tailNumber());
        assertEquals("Gulfstream G650", response.model());
        assertEquals(14, response.passengerCapacity());
        assertEquals(7000, response.rangeNauticalMiles());
        assertEquals(new BigDecimal("9500.00"), response.hourlyRate());
        assertEquals("CAI", response.currentLocationIata());
        assertEquals(Aircraft.AircraftStatus.AVAILABLE, response.status());
    }
}
