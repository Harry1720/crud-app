package com.harrydev.ticket_management_backend.category.dto.request;

import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CategoryStatusRequestDTO {

    @NotNull
    private CategoryStatus status;
}
