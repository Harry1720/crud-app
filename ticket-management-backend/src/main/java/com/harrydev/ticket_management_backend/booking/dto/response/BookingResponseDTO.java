package com.harrydev.ticket_management_backend.booking.dto.response;

import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.entity.PaymentMethod;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BookingResponseDTO {
    UUID id;
    String bookingCode;
    UUID userId;
    UUID eventId;
    String eventTitle;
    String eventLocation;
    String eventBannerImageUrl;
    OffsetDateTime eventStartDatetime;
    OffsetDateTime eventEndDatetime;
    Long totalAmount;
    BookingStatus status;
    String cancelReason;
    PaymentMethod paymentMethod;
    OffsetDateTime paidAt;
    OffsetDateTime expiresAt;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    List<BookingItemResponseDTO> items;
}
