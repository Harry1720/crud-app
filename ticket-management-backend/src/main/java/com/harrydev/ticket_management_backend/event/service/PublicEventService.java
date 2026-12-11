package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.common.dto.PageResponseDTO;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventImageResponseDTO;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.mapper.EventSearchMapper;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;
import java.util.List;

/** Cung cấp chức năng đọc event công khai cho khách và Customer. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicEventService {

    EventRepository eventRepository;
    EventMapper eventMapper;
    EventSearchMapper eventSearchMapper;
    EventMediaService eventMediaService;

    @Transactional(readOnly = true)
    public List<EventResponseDTO> getPublicEvents() {
        return eventRepository.findAllByStatusAndCategory_StatusAndDeletedAtIsNullOrderByStartDatetimeAsc(EventStatus.PUBLISHED, CategoryStatus.ACTIVE)
                .stream().map(eventMapper::toEventResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<EventResponseDTO> searchPublicEvents(
            String keyword,
            Long categoryId,
            LocalDate date,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int offset = safePage * safeSize;
        String normalizedKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;

        List<EventResponseDTO> items = eventSearchMapper.searchPublicEvents(
                normalizedKeyword, categoryId, date, safeSize, offset);
        long totalElements = eventSearchMapper.countPublicEvents(normalizedKeyword, categoryId, date);
        int totalPages = (int) Math.ceil((double) totalElements / safeSize);

        return PageResponseDTO.<EventResponseDTO>builder()
                .items(items)
                .page(safePage)
                .size(safeSize)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .build();
    }

    @Transactional(readOnly = true)
    public List<EventImageResponseDTO> getPublicEventImages(UUID id) {
        getPublicEvent(id);
        return eventMediaService.getEventImages(id);
    }

    /**
     * Lấy chi tiết event công khai theo ID.
     * Chỉ trả event PUBLISHED và chưa xóa mềm; trường hợp khác trả EVENT_NOT_FOUND.
     */
    @Transactional(readOnly = true)
    public EventResponseDTO getPublicEvent(UUID id) {
        return eventRepository.findByIdAndStatusAndCategory_StatusAndDeletedAtIsNull(id, EventStatus.PUBLISHED, CategoryStatus.ACTIVE)
                .map(eventMapper::toEventResponse)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
    }
}
