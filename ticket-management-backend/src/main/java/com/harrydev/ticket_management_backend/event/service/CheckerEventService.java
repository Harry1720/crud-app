package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventApprovalLogRepository;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Xử lý việc tra cứu, duyệt và từ chối event của Checker. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CheckerEventService {

    EventRepository eventRepository;
    EventApprovalLogRepository eventApprovalLogRepository;
    EventMapper eventMapper;
    UserRepository userRepository;

    /**
     * Lấy danh sách event chưa xóa và không ở trạng thái DRAFT để Checker tra cứu.
     * Bao gồm event chờ duyệt và các trạng thái đã xử lý như PUBLISHED, REJECTED,
     * CANCELLED.
     */
    @Transactional(readOnly = true)
    public List<EventResponseDTO> getEventsForChecker() {
        return eventRepository.findAllByStatusNotAndDeletedAtIsNullOrderByCreatedAtDesc(EventStatus.DRAFT)
                .stream().map(eventMapper::toEventResponse).toList();
    }

    /**
     * Lấy chi tiết event Checker được phép xem; event DRAFT hoặc đã xóa được coi
     * như không tồn tại.
     */
    @Transactional(readOnly = true)
    public EventResponseDTO getEvent(UUID id) {
        Event event = findViewableEvent(id);
        return eventMapper.toEventResponse(event);
    }

    /**
     * Duyệt event đang PENDING_APPROVAL và chuyển thành PUBLISHED.
     * Lưu trạng thái mới cùng approval log xác định Checker và hành động APPROVE.
     */
    @Transactional
    public EventResponseDTO approveEvent(UUID id, String keycloakId) {
        User checker = findChecker(keycloakId);
        Event event = findPendingEvent(id);
        event.setStatus(EventStatus.PUBLISHED);
        Event savedEvent = eventRepository.save(event);
        saveApprovalLog(savedEvent, EventApprovalAction.APPROVE, checker,
                EventStatus.PENDING_APPROVAL, EventStatus.PUBLISHED, null);
        return eventMapper.toEventResponse(savedEvent);
    }

    /**
     * Từ chối event đang PENDING_APPROVAL, chuyển thành REJECTED và ghi lý do vào
     * approval log.
     * Lý do được validate ở controller trước khi service được gọi.
     */
    @Transactional
    public EventResponseDTO rejectEvent(UUID id, String keycloakId, String comment) {
        User checker = findChecker(keycloakId);
        Event event = findPendingEvent(id);
        event.setStatus(EventStatus.REJECTED);
        Event savedEvent = eventRepository.save(event);
        saveApprovalLog(savedEvent, EventApprovalAction.REJECT, checker,
                EventStatus.PENDING_APPROVAL, EventStatus.REJECTED, comment.trim());
        return eventMapper.toEventResponse(savedEvent);
    }

    /** Chỉ cho phép Checker đọc event chưa xóa và không phải bản nháp. */
    private Event findViewableEvent(UUID id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        if (event.getDeletedAt() != null || event.getStatus() == EventStatus.DRAFT) {
            throw new AppException(ErrorCode.EVENT_NOT_FOUND);
        }
        return event;
    }

    /**
     * Tìm event chưa xóa đang chờ duyệt; mọi trạng thái khác đều không thể duyệt/từ
     * chối.
     */
    private Event findPendingEvent(UUID id) {
        Event event = eventRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        if (event.getStatus() != EventStatus.PENDING_APPROVAL) {
            throw new AppException(ErrorCode.EVENT_NOT_EDITABLE);
        }
        return event;
    }

    /**
     * Tra cứu User của Checker theo subject trong JWT để gắn người thực hiện vào
     * lịch sử duyệt.
     */
    private User findChecker(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    /** Lưu lịch sử duyệt/từ chối gắn với event và tài khoản Checker thực hiện. */
    private void saveApprovalLog(
            Event event,
            EventApprovalAction action,
            User checker,
            EventStatus fromStatus,
            EventStatus toStatus,
            String comment) {
        EventApprovalLog log = new EventApprovalLog();
        log.setEvent(event);
        log.setAction(action);
        log.setActionBy(checker);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setComment(comment);
        eventApprovalLogRepository.save(log);
    }
}
