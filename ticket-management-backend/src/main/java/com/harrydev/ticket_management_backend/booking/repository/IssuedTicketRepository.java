package com.harrydev.ticket_management_backend.booking.repository;

import com.harrydev.ticket_management_backend.booking.entity.IssuedTicket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface IssuedTicketRepository extends JpaRepository<IssuedTicket, UUID> {

    @EntityGraph(attributePaths = {"bookingItem", "bookingItem.ticket"})
    List<IssuedTicket> findAllByBookingItem_Booking_IdOrderByCreatedAtAsc(UUID bookingId);

    boolean existsByTicketCode(String ticketCode);
}
