package com.harrydev.ticket_management_backend.event.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CancelEventRequestDTO {

    @NotBlank(message = "INVALID_EVENT_CANCEL_REASON")
    @Size(max = 500, message = "INVALID_EVENT_CANCEL_REASON")
    private String reason;
}
