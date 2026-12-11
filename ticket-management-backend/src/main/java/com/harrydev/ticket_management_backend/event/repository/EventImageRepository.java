package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.EventImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventImageRepository extends JpaRepository<EventImage, Long> {
    List<EventImage> findAllByEvent_IdOrderBySortOrderAscIdAsc(UUID eventId);

    Optional<EventImage> findByIdAndEvent_Id(Long id, UUID eventId);
}
