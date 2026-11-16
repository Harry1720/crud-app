package com.harrydev.ticket_management_backend.event.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RejectEventRequestDTO {

    @NotBlank(message = "INVALID_REJECTION_COMMENT")
    @Size(max = 1000, message = "INVALID_REJECTION_COMMENT")
    private String comment;
}
