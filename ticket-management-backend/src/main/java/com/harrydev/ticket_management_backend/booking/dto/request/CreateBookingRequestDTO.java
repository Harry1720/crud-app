package com.harrydev.ticket_management_backend.booking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateBookingRequestDTO {

    @NotNull(message = "INVALID_BOOKING_EVENT")
    UUID eventId;

    @NotEmpty(message = "INVALID_BOOKING_ITEMS")
    @Valid
    List<BookingItemRequestDTO> items;

    @AssertTrue(message = "DUPLICATE_BOOKING_TICKET")
    public boolean isTicketIdsUnique() {
        if (items == null || items.isEmpty()) {
            return true;
        }
        Set<UUID> uniqueTicketIds = new HashSet<>();
        for (BookingItemRequestDTO item : items) {
            if (item != null && item.getTicketId() != null && !uniqueTicketIds.add(item.getTicketId())) {
                return false;
            }
        }
        return true;
    }
}
