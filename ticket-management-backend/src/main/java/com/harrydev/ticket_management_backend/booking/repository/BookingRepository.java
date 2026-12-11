package com.harrydev.ticket_management_backend.booking.repository;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    @EntityGraph(attributePaths = {"event", "items", "items.ticket"})
    List<Booking> findAllByUser_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"event", "user", "items", "items.ticket"})
    Optional<Booking> findWithDetailsById(UUID id);

    @Query("""
            SELECT b.user.id AS userId,
                   b.status AS status,
                   b.expiresAt AS expiresAt
            FROM Booking b
            WHERE b.id = :id
            """)
    Optional<BookingStatusProjection> findStatusProjectionById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT b.id
            FROM Booking b
            WHERE b.status = :status
              AND b.expiresAt <= :now
            """)
    List<UUID> findExpiredPendingBookingIds(@Param("status") BookingStatus status,
                                            @Param("now") OffsetDateTime now);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Booking b
            SET b.status = com.harrydev.ticket_management_backend.booking.entity.BookingStatus.COMPLETED
            WHERE b.status = com.harrydev.ticket_management_backend.booking.entity.BookingStatus.CONFIRMED
              AND b.event.endDatetime <= :now
            """)
    int markConfirmedBookingsCompleted(@Param("now") OffsetDateTime now);

    boolean existsByBookingCode(String bookingCode);

    @EntityGraph(attributePaths = {"event", "user", "items", "items.ticket"})
    List<Booking> findAllByEvent_IdAndStatus(UUID eventId, BookingStatus status);
}
