package com.harrydev.ticket_management_backend.ticket.repository;

import com.harrydev.ticket_management_backend.ticket.entity.Ticket;
import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    List<Ticket> findAllByEvent_IdAndStatusAndDeletedAtIsNull(UUID eventId, TicketStatus status);

    List<Ticket> findAllByEvent_Id(UUID eventId);

    Optional<Ticket> findByIdAndStatusAndDeletedAtIsNull(UUID ticketId, TicketStatus status);

    Optional<Ticket> findByIdAndDeletedAtIsNotNull(UUID ticketId);

    boolean existsByTicketNameIgnoreCase(String name);

    boolean existsByTicketNameIgnoreCaseAndIdNot(String name, UUID id);

}
