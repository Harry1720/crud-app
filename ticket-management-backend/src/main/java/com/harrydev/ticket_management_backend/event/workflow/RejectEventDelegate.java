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

/** Delegate chuyển trạng thái event sang REJECTED và ghi log REJECT kèm lý do từ chối. */
@Component("rejectEventDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RejectEventDelegate implements JavaDelegate {

    EventApprovalWorkflowSupport workflowSupport;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        String comment = (String) execution.getVariable("comment");
        Event savedEvent = workflowSupport.transitionAndLog(
                execution,
                "checkerId",
                EventStatus.REJECTED,
                EventApprovalAction.REJECT,
                false,
                comment);

        notificationService.notifyUser(
                savedEvent.getOrganizer(),
                NotificationType.EVENT_REJECTED,
                "Sự kiện bị từ chối",
                "Sự kiện \"" + savedEvent.getTitle() + "\" đã bị từ chối với lý do: " + comment,
                "EVENT",
                savedEvent.getId().toString(),
                true);
    }
}
