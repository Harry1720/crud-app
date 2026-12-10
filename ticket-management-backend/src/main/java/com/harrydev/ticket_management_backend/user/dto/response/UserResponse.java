package com.harrydev.ticket_management_backend.user.dto.response;

import com.harrydev.ticket_management_backend.user.entity.UserStatus;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)

public class UserResponse {
    UUID id;
    String keycloakId;
    String username;
    OffsetDateTime createdAt;
    OffsetDateTime updatedAt;
    String firstName;
    String lastName;
    String email;
    String phoneNumber;
    LocalDate dateOfBirth;
    String gender;
    String avatarUrl;
    String avatarPublicId;
    UserStatus status;
    String role;
}
