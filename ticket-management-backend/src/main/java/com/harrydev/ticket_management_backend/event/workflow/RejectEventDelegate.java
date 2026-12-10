package com.harrydev.ticket_management_backend.event.workflow;

import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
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

    @Override
    public void execute(DelegateExecution execution) {
        String comment = (String) execution.getVariable("comment");
        workflowSupport.transitionAndLog(
                execution,
                "checkerId",
                EventStatus.REJECTED,
                EventApprovalAction.REJECT,
                false,
                comment);
    }
}
