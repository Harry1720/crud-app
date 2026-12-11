package com.harrydev.ticket_management_backend.ticket.repository;

import com.harrydev.ticket_management_backend.ticket.entity.Ticket;
import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :ticketId and t.deletedAt is null")
    Optional<Ticket> findActiveByIdForUpdate(@Param("ticketId") UUID ticketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :ticketId and t.deletedAt is not null")
    Optional<Ticket> findDeletedByIdForUpdate(@Param("ticketId") UUID ticketId);

    boolean existsByEvent_IdAndTicketNameIgnoreCase(UUID eventId, String name);

    boolean existsByEvent_IdAndTicketNameIgnoreCaseAndIdNot(UUID eventId, String name, UUID id);

    @Query("select coalesce(sum(case when t.deletedAt is null then t.quantityTotal else t.quantitySold + t.quantityHeld end), 0) " +
            "from Ticket t where t.event.id = :eventId")
    long sumAllocatedCapacityByEventId(@Param("eventId") UUID eventId);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Ticket t
            SET t.quantityHeld = t.quantityHeld + :quantity
            WHERE t.id = :ticketId
              AND t.event.id = :eventId
              AND t.status = com.harrydev.ticket_management_backend.ticket.entity.TicketStatus.ACTIVE
              AND t.deletedAt IS NULL
              AND (t.quantityTotal - t.quantitySold - t.quantityHeld) >= :quantity
            """)
    int holdTickets(@Param("ticketId") UUID ticketId,
                    @Param("eventId") UUID eventId,
                    @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Ticket t
            SET t.quantityHeld = t.quantityHeld - :quantity,
                t.quantitySold = t.quantitySold + :quantity
            WHERE t.id = :ticketId
              AND t.quantityHeld >= :quantity
            """)
    int confirmHeldTickets(@Param("ticketId") UUID ticketId,
                           @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Ticket t
            SET t.quantityHeld = t.quantityHeld - :quantity
            WHERE t.id = :ticketId
              AND t.quantityHeld >= :quantity
            """)
    int releaseHeldTickets(@Param("ticketId") UUID ticketId,
                           @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Ticket t
            SET t.quantitySold = t.quantitySold - :quantity
            WHERE t.id = :ticketId
              AND t.quantitySold >= :quantity
            """)
    int releaseSoldTickets(@Param("ticketId") UUID ticketId,
                           @Param("quantity") int quantity);

}
