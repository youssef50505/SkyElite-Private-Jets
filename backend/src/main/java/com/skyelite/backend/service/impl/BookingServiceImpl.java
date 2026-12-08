package com.skyelite.backend.service.impl;

import com.skyelite.backend.dto.request.CreateCharterBookingRequest;
import com.skyelite.backend.dto.response.CharterBookingResponse;
import com.skyelite.backend.entity.CharterBooking;
import com.skyelite.backend.entity.Flight;
import com.skyelite.backend.entity.User;
import com.skyelite.backend.mapper.CharterBookingMapper;
import com.skyelite.backend.repository.CharterBookingRepository;
import com.skyelite.backend.repository.FlightRepository;
import com.skyelite.backend.repository.UserRepository;
import com.skyelite.backend.service.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
public class BookingServiceImpl implements BookingService {

    private final CharterBookingRepository charterBookingRepository;
    private final UserRepository userRepository;
    private final FlightRepository flightRepository;
    private final CharterBookingMapper bookingMapper;

    /** The fare the flight publishes for a cabin class, or a refusal that names the problem. */
    private static BigDecimal fareFor(Flight flight, String requestedCabin) {
        String cabin = requestedCabin == null || requestedCabin.isBlank()
                ? "ECONOMY"
                : requestedCabin.trim().toUpperCase(Locale.ROOT).replace(' ', '_');

        BigDecimal fare = switch (cabin) {
            case "ECONOMY" -> flight.getEconomyPrice();
            case "PREMIUM_ECONOMY" -> flight.getPremiumEconomyPrice();
            case "BUSINESS" -> flight.getBusinessPrice();
            case "FIRST", "FIRST_CLASS" -> flight.getFirstClassPrice();
            default -> throw new IllegalArgumentException(
                    "Unknown cabin class '" + requestedCabin + "'. Use ECONOMY, PREMIUM_ECONOMY, BUSINESS or FIRST.");
        };
        if (fare == null) {
            throw new IllegalArgumentException("This flight has no " + cabin + " fare.");
        }
        return fare;
    }

    @Override
    @Transactional
    public CharterBookingResponse createBooking(CreateCharterBookingRequest request, String passengerEmail) {
        User passenger = userRepository.findByEmail(passengerEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Flight flight = flightRepository.findById(request.flightId())
                .orElseThrow(() -> new IllegalArgumentException("Flight not found"));

        if (flight.getStatus() != Flight.FlightStatus.SCHEDULED) {
            throw new IllegalArgumentException("This flight is " + flight.getStatus() + " and cannot be booked.");
        }
        if (flight.getScheduledDeparture().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("This flight departed on " + flight.getScheduledDeparture() + " and cannot be booked.");
        }
        String cabin = request.cabinClass() == null || request.cabinClass().isBlank()
                ? "ECONOMY"
                : request.cabinClass().trim().toUpperCase(Locale.ROOT).replace(' ', '_');

        CharterBooking booking = bookingMapper.toEntity(request);
        booking.setPassenger(passenger);
        booking.setFlight(flight);
        booking.setCabinClass(cabin);
        booking.setTotalAmount(fareFor(flight, cabin));
        booking.setBookingReference(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setBookingDate(LocalDateTime.now());

        CharterBooking saved = charterBookingRepository.save(booking);
        return bookingMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CharterBookingResponse> getMyBookings(String passengerEmail) {
        User passenger = userRepository.findByEmail(passengerEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return bookingMapper.toResponseList(charterBookingRepository.findByPassengerOrderByBookingDateDesc(passenger));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CharterBookingResponse> getAllBookings() {
        return bookingMapper.toResponseList(charterBookingRepository.findAll());
    }

    @Override
    @Transactional
    public void updateBookingStatus(String reference, String status) {
        CharterBooking booking = charterBookingRepository.findByBookingReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        booking.setStatus(CharterBooking.BookingStatus.valueOf(status.toUpperCase()));
        charterBookingRepository.save(booking);
    }
}
