package com.harrydev.ticket_management_backend.event.workflow;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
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

    @Override
    public void execute(DelegateExecution execution) {
        workflowSupport.transitionAndLog(
                execution,
                "checkerId",
                EventStatus.PUBLISHED,
                EventApprovalAction.APPROVE,
                false,
                null);
    }
}
