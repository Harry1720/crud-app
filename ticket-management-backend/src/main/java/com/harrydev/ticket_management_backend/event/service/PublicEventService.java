package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Cung cấp chức năng đọc event công khai cho khách và Customer. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PublicEventService {

    EventRepository eventRepository;
    EventMapper eventMapper;

    /**
     * Lấy chi tiết event công khai theo ID.
     * Chỉ trả event PUBLISHED và chưa xóa mềm; trường hợp khác trả EVENT_NOT_FOUND.
     */
    @Transactional(readOnly = true)
    public EventResponseDTO getPublicEvent(UUID id) {
        return eventRepository.findByIdAndStatusAndDeletedAtIsNull(id, EventStatus.PUBLISHED)
                .map(eventMapper::toEventResponse)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
    }
}
