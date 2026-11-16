package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {
    List<Event> findAllByOrganizer_IdOrderByCreatedAtDesc(UUID organizerId);

    // Admin lấy toàn bộ sự kiện, gồm mọi trạng thái và cả sự kiện đã xóa mềm.
    List<Event> findAllByOrderByCreatedAtDesc();

    List<Event> findAllByStatusNotAndDeletedAtIsNullOrderByCreatedAtDesc(EventStatus status);

    // Các truy vấn xem/sửa thông thường chỉ tìm sự kiện chưa bị xóa mềm.
    Optional<Event> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Event> findByIdAndDeletedAtIsNotNull(UUID id);

    Optional<Event> findByIdAndStatusAndDeletedAtIsNull(UUID id, EventStatus status);
}
