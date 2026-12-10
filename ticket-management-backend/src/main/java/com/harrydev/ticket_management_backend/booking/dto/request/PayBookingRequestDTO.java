package com.harrydev.ticket_management_backend.booking.dto.request;

import com.harrydev.ticket_management_backend.booking.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PayBookingRequestDTO {

    @NotNull(message = "INVALID_PAYMENT_METHOD")
    PaymentMethod paymentMethod;
}
