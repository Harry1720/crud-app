package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventApprovalLogRepository extends JpaRepository<EventApprovalLog, Long> {
    @EntityGraph(attributePaths = {"actionBy"})
    List<EventApprovalLog> findAllByEvent_IdOrderByCreatedAtDesc(UUID eventId);
}
