package com.harrydev.ticket_management_backend.ticket.mapper;

import com.harrydev.ticket_management_backend.ticket.dto.request.TicketRequestDTO;
import com.harrydev.ticket_management_backend.ticket.dto.response.TicketResponseDTO;
import com.harrydev.ticket_management_backend.ticket.entity.Ticket;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TicketMapper {
    List<TicketResponseDTO> toListTicket(List<Ticket> ticket);

    @Mapping(source = "id", target = "ticketID")
    @Mapping(source = "event.id", target = "eventID")
    TicketResponseDTO toTicket(Ticket ticket);

    @Mapping(target = "event", ignore = true)
    @Mapping(target = "quantitySold", ignore = true)
    @Mapping(target = "quantityHeld", ignore = true)
    void applyRequestToTicket(TicketRequestDTO request, @MappingTarget Ticket ticket);
}
