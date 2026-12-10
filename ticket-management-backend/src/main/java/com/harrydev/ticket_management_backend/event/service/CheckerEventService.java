package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.event.workflow.EventApprovalWorkflowSupport;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.task.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Xử lý việc tra cứu, duyệt và từ chối event của Checker thông qua Camunda 7. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CheckerEventService {

    EventRepository eventRepository;
    EventMapper eventMapper;
    UserRepository userRepository;
    TaskService taskService;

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
     * Duyệt event đang PENDING_APPROVAL bằng cách hoàn thành User Task trên Camunda;
     * ApproveEventDelegate sẽ chuyển trạng thái sang PUBLISHED và ghi log APPROVE.
     */
    @Transactional
    public EventResponseDTO approveEvent(UUID id, String keycloakId) {
        return completeReviewTask(id, keycloakId, true, null);
    }

    /**
     * Từ chối event đang PENDING_APPROVAL bằng cách hoàn thành User Task trên Camunda;
     * RejectEventDelegate sẽ chuyển trạng thái sang REJECTED và ghi log REJECT kèm lý do.
     */
    @Transactional
    public EventResponseDTO rejectEvent(UUID id, String keycloakId, String comment) {
        return completeReviewTask(id, keycloakId, false, comment.trim());
    }

    private EventResponseDTO completeReviewTask(UUID id, String keycloakId, boolean approved, String comment) {
        User checker = findChecker(keycloakId);
        Event event = findPendingEvent(id);

        if (event.getOrganizer().getId().equals(checker.getId())) {
            throw new AppException(ErrorCode.SELF_APPROVAL_NOT_ALLOWED);
        }

        Task reviewTask = taskService.createTaskQuery()
                .processDefinitionKey(EventApprovalWorkflowSupport.PROCESS_KEY)
                .processInstanceBusinessKey(id.toString())
                .active()
                .singleResult();
        if (reviewTask == null) {
            throw new AppException(ErrorCode.WORKFLOW_TASK_NOT_FOUND);
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", approved);
        variables.put("checkerId", checker.getId().toString());
        variables.put("comment", comment);

        taskService.complete(reviewTask.getId(), variables);

        Event updatedEvent = eventRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        return eventMapper.toEventResponse(updatedEvent);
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
}
