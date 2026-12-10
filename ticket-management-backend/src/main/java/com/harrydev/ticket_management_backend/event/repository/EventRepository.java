package com.harrydev.ticket_management_backend.event.repository;

import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {
    List<Event> findAllByOrganizer_IdOrderByCreatedAtDesc(UUID organizerId);

    // Admin lấy toàn bộ sự kiện, gồm mọi trạng thái và cả sự kiện đã xóa mềm.
    List<Event> findAllByOrderByCreatedAtDesc();

    List<Event> findAllByStatusNotAndDeletedAtIsNullOrderByCreatedAtDesc(EventStatus status);

    List<Event> findAllByStatusAndCategory_StatusAndDeletedAtIsNullOrderByStartDatetimeAsc(EventStatus status, CategoryStatus categoryStatus);

    // Các truy vấn xem/sửa thông thường chỉ tìm sự kiện chưa bị xóa mềm.
    Optional<Event> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id and e.deletedAt is null")
    Optional<Event> findActiveByIdForUpdate(@Param("id") UUID id);

    Optional<Event> findByIdAndDeletedAtIsNotNull(UUID id);

    Optional<Event> findByIdAndStatusAndDeletedAtIsNull(UUID id, EventStatus status);

    Optional<Event> findByIdAndStatusAndCategory_StatusAndDeletedAtIsNull(UUID id, EventStatus status, CategoryStatus categoryStatus);
}
