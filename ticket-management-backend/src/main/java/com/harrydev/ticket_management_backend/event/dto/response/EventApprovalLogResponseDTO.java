package com.harrydev.ticket_management_backend.event.dto.response;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class EventApprovalLogResponseDTO {
    private Long id;
    private UUID eventId;
    private EventApprovalAction action;
    private UUID actionById;
    private String actionByName;
    private String actionByEmail;
    private EventStatus fromStatus;
    private EventStatus toStatus;
    private String comment;
    private OffsetDateTime createdAt;
}
