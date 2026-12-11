package com.harrydev.ticket_management_backend.user.dto.request;

import com.harrydev.ticket_management_backend.user.entity.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateUserStatusRequestDTO {

    @NotNull(message = "INVALID_REQUEST_BODY")
    private UserStatus status;
}
