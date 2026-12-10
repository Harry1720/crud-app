package com.harrydev.ticket_management_backend.booking.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookingItemResponseDTO {
    UUID id;
    UUID ticketId;
    String ticketName;
    int quantity;
    Long unitPrice;
    Long subtotal;
}
