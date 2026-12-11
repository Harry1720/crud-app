package com.harrydev.ticket_management_backend.refund.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateRefundRequestDTO {

    @NotBlank(message = "INVALID_REFUND_REASON")
    @Size(max = 1000, message = "INVALID_REFUND_REASON")
    private String reason;
}
