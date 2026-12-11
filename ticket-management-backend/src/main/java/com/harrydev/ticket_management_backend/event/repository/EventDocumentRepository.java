package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.EventDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventDocumentRepository extends JpaRepository<EventDocument, Long> {
    List<EventDocument> findAllByEvent_IdOrderByCreatedAtDesc(UUID eventId);

    Optional<EventDocument> findByIdAndEvent_Id(Long id, UUID eventId);
}
