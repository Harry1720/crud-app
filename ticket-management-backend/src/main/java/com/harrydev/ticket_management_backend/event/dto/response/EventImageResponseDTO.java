package com.harrydev.ticket_management_backend.event.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class EventImageResponseDTO {
    private Long id;
    private UUID eventId;
    private String imageUrl;
    private Integer sortOrder;
    private OffsetDateTime createdAt;
}
