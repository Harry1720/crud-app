package com.harrydev.ticket_management_backend.notification.dto.response;

import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class NotificationResponseDTO {
    private UUID id;
    private NotificationType type;
    private String title;
    private String content;
    private String refType;
    private String refId;
    private boolean read;
    private OffsetDateTime createdAt;
}
