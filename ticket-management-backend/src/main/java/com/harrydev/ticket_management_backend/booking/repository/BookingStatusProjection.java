package com.harrydev.ticket_management_backend.booking.repository;

import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface BookingStatusProjection {
    UUID getUserId();
    BookingStatus getStatus();
    OffsetDateTime getExpiresAt();
}
