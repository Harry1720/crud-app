package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Cung cấp chức năng tra cứu toàn bộ event dành cho Admin. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AdminEventService {

    EventRepository eventRepository;
    EventMapper eventMapper;

    /** Lấy mọi event, mọi trạng thái, kể cả đã xóa mềm; sắp xếp event mới tạo trước. */
    @Transactional(readOnly = true)
    public List<EventResponseDTO> getAllEvents() {
        return eventRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(eventMapper::toEventResponse).toList();
    }

    /** Lấy chi tiết event theo ID mà không lọc trạng thái hoặc deletedAt; quyền Admin do SecurityConfig kiểm soát. */
    @Transactional(readOnly = true)
    public EventResponseDTO getEvent(UUID id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        return eventMapper.toEventResponse(event);
    }
}
