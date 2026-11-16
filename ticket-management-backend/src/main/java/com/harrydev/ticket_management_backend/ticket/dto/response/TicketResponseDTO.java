package com.harrydev.ticket_management_backend.ticket.dto.response;

import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)

public class TicketResponseDTO {
    UUID eventID;
    UUID ticketID;

    String ticketName;

    Long price;

    int quantityTotal;
    int quantitySold;
    int quantityHeld;

    OffsetDateTime saleStartDatetime;
    OffsetDateTime saleEndDatetime;

    int maxPerBooking;

    TicketStatus status;

    OffsetDateTime deletedAt;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
}
