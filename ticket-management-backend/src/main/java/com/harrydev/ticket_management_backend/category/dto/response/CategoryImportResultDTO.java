package com.harrydev.ticket_management_backend.category.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class CategoryImportResultDTO {
    private int importedCount;
    private List<String> errors;
}
