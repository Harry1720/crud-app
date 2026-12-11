package com.harrydev.ticket_management_backend.event.workflow;

import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

/** Delegate chuyển trạng thái event sang PUBLISHED và ghi log APPROVE khi Checker đồng ý duyệt. */
@Component("approveEventDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApproveEventDelegate implements JavaDelegate {

    EventApprovalWorkflowSupport workflowSupport;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        Event savedEvent = workflowSupport.transitionAndLog(
                execution,
                "checkerId",
                EventStatus.PUBLISHED,
                EventApprovalAction.APPROVE,
                false,
                null);

        notificationService.notifyUser(
                savedEvent.getOrganizer(),
                NotificationType.EVENT_APPROVED,
                "Sự kiện đã được phê duyệt",
                "Sự kiện \"" + savedEvent.getTitle() + "\" đã được Checker duyệt và xuất bản công khai.",
                "EVENT",
                savedEvent.getId().toString(),
                true);
    }
}
