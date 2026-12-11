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

/** Delegate chuyển trạng thái event sang PENDING_APPROVAL và ghi log SUBMIT khi bắt đầu quy trình duyệt. */
@Component("setPendingApprovalDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SetPendingApprovalDelegate implements JavaDelegate {

    EventApprovalWorkflowSupport workflowSupport;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        Event savedEvent = workflowSupport.transitionAndLog(
                execution,
                "organizerId",
                EventStatus.PENDING_APPROVAL,
                EventApprovalAction.SUBMIT,
                true,
                null);

        notificationService.notifyRole(
                "CHECKER",
                NotificationType.EVENT_SUBMITTED,
                "Sự kiện mới chờ duyệt",
                "Sự kiện \"" + savedEvent.getTitle() + "\" đã được gửi để bạn kiểm tra và phê duyệt.",
                "EVENT",
                savedEvent.getId().toString(),
                true);
    }
}
