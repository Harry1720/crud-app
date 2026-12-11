package com.harrydev.ticket_management_backend.event.workflow;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.repository.EventApprovalLogRepository;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Hỗ trợ cập nhật trạng thái event và ghi log nhất quán cho các JavaDelegate của quy trình duyệt event. */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventApprovalWorkflowSupport {

    public static final String PROCESS_KEY = "event_approval_process";

    EventRepository eventRepository;
    EventApprovalLogRepository eventApprovalLogRepository;
    UserRepository userRepository;

    public Event transitionAndLog(
            DelegateExecution execution,
            String actorVariableName,
            EventStatus targetStatus,
            EventApprovalAction action,
            boolean saveProcessInstanceId,
            String comment) {
        UUID eventId = UUID.fromString((String) execution.getVariable("eventId"));
        UUID actorId = UUID.fromString((String) execution.getVariable(actorVariableName));

        Event event = eventRepository.findByIdAndDeletedAtIsNull(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        EventStatus previousStatus = event.getStatus();
        event.setStatus(targetStatus);
        if (saveProcessInstanceId) {
            event.setProcessInstanceId(execution.getProcessInstanceId());
        }
        Event savedEvent = eventRepository.save(event);

        EventApprovalLog log = new EventApprovalLog();
        log.setEvent(savedEvent);
        log.setAction(action);
        log.setActionBy(actor);
        log.setFromStatus(previousStatus);
        log.setToStatus(targetStatus);
        log.setComment(comment);
        eventApprovalLogRepository.save(log);
        return savedEvent;
    }
}
