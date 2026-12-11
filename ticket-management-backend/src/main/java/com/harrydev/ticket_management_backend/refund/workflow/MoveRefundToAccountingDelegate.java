package com.harrydev.ticket_management_backend.refund.workflow;

import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import com.harrydev.ticket_management_backend.refund.entity.RefundRequest;
import com.harrydev.ticket_management_backend.refund.entity.RefundStatus;
import com.harrydev.ticket_management_backend.refund.repository.RefundRequestRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component("moveRefundToAccountingDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MoveRefundToAccountingDelegate implements JavaDelegate {

    RefundRequestRepository refundRequestRepository;
    UserRepository userRepository;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        UUID refundId = UUID.fromString((String) execution.getVariable("refundId"));
        UUID actorId = UUID.fromString((String) execution.getVariable("actorId"));
        String comment = (String) execution.getVariable("comment");

        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));
        User checker = userRepository.findById(actorId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        refund.setStatus(RefundStatus.PENDING_ACCOUNTING);
        refund.setReviewedBy(checker);
        refund.setReviewedAt(OffsetDateTime.now());
        refund.setReviewedComment(comment);
        refundRequestRepository.save(refund);

        notificationService.notifyUser(
                refund.getRequestedBy(),
                NotificationType.REFUND_APPROVED_REVIEW,
                "Yêu cầu hoàn vé đã qua bước kiểm tra",
                "Yêu cầu hoàn vé cho đơn " + refund.getBooking().getBookingCode()
                        + " đã được Checker thông qua và chuyển sang bộ phận kế toán (Admin) xử lý.",
                "BOOKING",
                refund.getBooking().getId().toString(),
                false);

        notificationService.notifyRole(
                "ADMIN",
                NotificationType.REFUND_APPROVED_REVIEW,
                "Yêu cầu hoàn vé chờ kế toán duyệt",
                "Đơn " + refund.getBooking().getBookingCode() + " đã được Checker duyệt bước 1, chờ Admin hoàn tiền.",
                "REFUND",
                refund.getId().toString(),
                false);
    }
}
