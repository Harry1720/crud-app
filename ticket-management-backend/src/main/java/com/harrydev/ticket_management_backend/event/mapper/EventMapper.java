package com.harrydev.ticket_management_backend.event.mapper;

import com.harrydev.ticket_management_backend.event.dto.request.EventRequestDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface EventMapper {

    @Mapping(target = "categoryId", source = "category.id")
    // lấy id từ category bên trong event, gán giá trị đó vào categoryId của
    // EventResponseDTO.
    @Mapping(target = "categoryName", source = "category.name")
    // lấy event.getCategory().getName() và gán vào categoryName.
    @Mapping(target = "categoryStatus", source = "category.status")
    // Trả trạng thái danh mục để Admin có thể phân biệt danh mục đang hoạt động/vô hiệu.
    @Mapping(target = "organizerId", source = "organizer.id")
    // lấy event.getOrganizer().getId() và gán vào organizerId.
    EventResponseDTO toEventResponse(Event event);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "organizer", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "cancelReason", ignore = true)
    @Mapping(target = "processInstanceId", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "bannerImagePublicId", ignore = true)
    void applyRequestToEvent(EventRequestDTO request, @MappingTarget Event event);
}
