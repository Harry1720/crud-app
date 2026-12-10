package com.harrydev.ticket_management_backend.booking.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookingItemRequestDTO {

    @NotNull(message = "INVALID_BOOKING_TICKET_ID")
    UUID ticketId;

    @NotNull(message = "INVALID_BOOKING_QUANTITY")
    @Positive(message = "INVALID_BOOKING_QUANTITY")
    Integer quantity;
}
