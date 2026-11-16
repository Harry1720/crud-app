package com.harrydev.ticket_management_backend.event.entity;

import com.harrydev.ticket_management_backend.category.entity.Category;
import com.harrydev.ticket_management_backend.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "events")
@Check(constraints = "end_datetime > start_datetime")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(length = 255)
    private String location;

    private Integer capacity;

    @Column(length = 500)
    private String bannerImageUrl;

    @Column(length = 500)
    private String bannerImagePublicId;

    private OffsetDateTime startDatetime;

    private OffsetDateTime endDatetime;

    private OffsetDateTime registrationStart;

    private OffsetDateTime registrationEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status = EventStatus.DRAFT;

    @Column(length = 500)
    private String cancelReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @Column(length = 64)
    private String processInstanceId;
    // processInstanceId dùng để lưu ID của một lượt chạy quy trình duyệt trên
    // Camunda, liên kết bản ghi event trong ứng dụng với quy trình bên Camunda. ID
    // này khác event.id: một ID chỉ quy trình, một ID chỉ event.
    // Camunda dùng process instance để đại diện cho một lần thực thi quy trình đã
    // định nghĩa.

    private OffsetDateTime deletedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private OffsetDateTime updatedAt;
}
