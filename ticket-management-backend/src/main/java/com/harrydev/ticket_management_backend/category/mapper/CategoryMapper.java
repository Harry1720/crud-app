package com.harrydev.ticket_management_backend.category.mapper;

import com.harrydev.ticket_management_backend.category.dto.request.CategoryRequestDTO;
import com.harrydev.ticket_management_backend.category.dto.response.CategoryResponseDTO;
import com.harrydev.ticket_management_backend.category.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    CategoryResponseDTO toResponse(Category category);

    List<CategoryResponseDTO> toResponseList(List<Category> categories);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "bannerImageUrl", ignore = true)
    @Mapping(target = "bannerImagePublicId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void applyRequestToCategory(CategoryRequestDTO request, @MappingTarget Category category);
}
