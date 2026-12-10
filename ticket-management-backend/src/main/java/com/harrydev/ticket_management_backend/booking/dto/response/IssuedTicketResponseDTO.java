package com.harrydev.ticket_management_backend.booking.dto.response;

import com.harrydev.ticket_management_backend.booking.entity.IssuedTicketStatus;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class IssuedTicketResponseDTO {
    UUID id;
    UUID bookingItemId;
    UUID ticketId;
    String ticketName;
    String ticketCode;
    Long unitPrice;
    IssuedTicketStatus status;
    OffsetDateTime createdAt;
}
