package com.skyelite.backend.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * A booking request. It carries no amount: the fare is the flight's published price for the
 * chosen cabin class, so a caller cannot choose what a charter costs.
 */
public record CreateCharterBookingRequest(
        @NotNull UUID flightId,
        String cabinClass,
        String specialRequests
) {}
