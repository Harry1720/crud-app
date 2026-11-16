package com.harrydev.ticket_management_backend.event.dto.response;

import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class EventResponseDTO {
    private UUID id;
    private String title;
    private String description;
    private Long categoryId;
    private String categoryName;
    private CategoryStatus categoryStatus;
    private String location;
    private Integer capacity;
    private String bannerImageUrl;
    private OffsetDateTime startDatetime;
    private OffsetDateTime endDatetime;
    private OffsetDateTime registrationStart;
    private OffsetDateTime registrationEnd;
    private EventStatus status;
    private String cancelReason;
    private UUID organizerId;
    private OffsetDateTime deletedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
