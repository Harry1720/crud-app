package com.harrydev.ticket_management_backend.refund.repository;

import com.harrydev.ticket_management_backend.refund.entity.RefundRequest;
import com.harrydev.ticket_management_backend.refund.entity.RefundStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefundRequestRepository extends JpaRepository<RefundRequest, UUID> {

    @EntityGraph(attributePaths = {"booking", "booking.event", "requestedBy", "reviewedBy", "accountingBy"})
    List<RefundRequest> findAllByRequestedBy_IdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"booking", "booking.event", "requestedBy", "reviewedBy", "accountingBy"})
    List<RefundRequest> findAllByStatusInOrderByCreatedAtDesc(Collection<RefundStatus> statuses);

    @EntityGraph(attributePaths = {"booking", "booking.event", "requestedBy", "reviewedBy", "accountingBy"})
    List<RefundRequest> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"booking", "booking.event", "requestedBy", "reviewedBy", "accountingBy"})
    Optional<RefundRequest> findWithDetailsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RefundRequest r WHERE r.id = :id")
    Optional<RefundRequest> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByBooking_IdAndStatusIn(UUID bookingId, Collection<RefundStatus> statuses);

    long countByStatusIn(Collection<RefundStatus> statuses);
}
