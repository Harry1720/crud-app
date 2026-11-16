package com.harrydev.ticket_management_backend.category.dto.response;

import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)

public class CategoryResponseDTO {
    Long id;
    String name;
    String description;
    String bannerImageUrl;
    CategoryStatus status;
    OffsetDateTime deletedAt;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
}
