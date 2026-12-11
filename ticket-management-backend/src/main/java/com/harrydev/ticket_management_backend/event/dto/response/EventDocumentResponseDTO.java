package com.harrydev.ticket_management_backend.event.dto.response;

import com.harrydev.ticket_management_backend.event.entity.EventDocumentType;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class EventDocumentResponseDTO {
    private Long id;
    private UUID eventId;
    private EventDocumentType docType;
    private String fileName;
    private String fileUrl;
    private String uploadedByName;
    private OffsetDateTime createdAt;
}
