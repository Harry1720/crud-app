package com.harrydev.ticket_management_backend.refund.dto.response;

import com.harrydev.ticket_management_backend.refund.entity.RefundStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class RefundResponseDTO {
    private UUID id;
    private UUID bookingId;
    private String bookingCode;
    private UUID eventId;
    private String eventTitle;
    private UUID requestedById;
    private String requestedByName;
    private String requestedByEmail;
    private String reason;
    private Long refundAmount;
    private RefundStatus status;
    private String reviewedByName;
    private OffsetDateTime reviewedAt;
    private String reviewedComment;
    private String accountingByName;
    private OffsetDateTime accountingAt;
    private String accountingComment;
    private String rejectionReason;
    private String processInstanceId;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
