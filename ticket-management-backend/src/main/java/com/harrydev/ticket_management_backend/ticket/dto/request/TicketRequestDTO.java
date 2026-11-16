package com.harrydev.ticket_management_backend.ticket.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketRequestDTO {

    @NotBlank(message = "INVALID_TICKET_NAME")
    @Size(max = 255, message = "INVALID_TICKET_NAME")
    String ticketName;

    @NotNull(message = "INVALID_TICKET_PRICE")
    @PositiveOrZero(message = "INVALID_TICKET_PRICE")
    Long price;

    @Positive(message = "INVALID_TICKET_QUANTITY")
    int quantityTotal;

    @PositiveOrZero(message = "INVALID_TICKET_QUANTITY")
    int quantitySold;

    @PositiveOrZero(message = "INVALID_TICKET_QUANTITY")
    int quantityHeld;

    OffsetDateTime saleStartDatetime;
    OffsetDateTime saleEndDatetime;

    @Positive(message = "INVALID_TICKET_MAX_PER_BOOKING")
    int maxPerBooking;

    @AssertTrue(message = "INVALID_TICKET_INVENTORY")
    public boolean isInventoryWithinTotal() {
        return (long) quantitySold + quantityHeld <= quantityTotal;
    }

    @AssertTrue(message = "INVALID_TICKET_MAX_PER_BOOKING")
    public boolean isMaxPerBookingWithinTotal() {
        return maxPerBooking <= quantityTotal;
    }

    @AssertTrue(message = "INVALID_TICKET_SALE_DATES")
    public boolean isSaleDateRangeValid() {
        return saleStartDatetime == null || saleEndDatetime == null
                || saleEndDatetime.isAfter(saleStartDatetime);
    }
}
