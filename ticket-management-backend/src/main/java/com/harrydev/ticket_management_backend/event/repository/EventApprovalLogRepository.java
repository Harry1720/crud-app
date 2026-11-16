package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventApprovalLogRepository extends JpaRepository<EventApprovalLog, Long> {
}
