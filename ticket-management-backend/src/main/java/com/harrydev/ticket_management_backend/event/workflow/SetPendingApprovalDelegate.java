package com.harrydev.ticket_management_backend.event.workflow;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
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

    @Override
    public void execute(DelegateExecution execution) {
        workflowSupport.transitionAndLog(
                execution,
                "organizerId",
                EventStatus.PENDING_APPROVAL,
                EventApprovalAction.SUBMIT,
                true,
                null);
    }
}
