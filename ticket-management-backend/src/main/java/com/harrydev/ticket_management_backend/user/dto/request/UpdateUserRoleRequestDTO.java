package com.harrydev.ticket_management_backend.user.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserRoleRequestDTO {

    @NotNull(message = "ROLE_CHANGE_NOT_ALLOWED")
    private AssignableUserRole role;
}
