package com.harrydev.ticket_management_backend.ticket.dto.request;

import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TicketStatusRequestDTO {
    @NotNull(message = "INVALID_TICKET_STATUS")
    private TicketStatus status;
}
