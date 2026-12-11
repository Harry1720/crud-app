package com.harrydev.ticket_management_backend.refund.workflow;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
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

@Component("rejectRefundDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RejectRefundDelegate implements JavaDelegate {

    RefundRequestRepository refundRequestRepository;
    BookingRepository bookingRepository;
    UserRepository userRepository;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        UUID refundId = UUID.fromString((String) execution.getVariable("refundId"));
        UUID actorId = UUID.fromString((String) execution.getVariable("actorId"));
        String rejectionReason = (String) execution.getVariable("rejectionReason");
        String rejectedStage = (String) execution.getVariable("rejectedStage");

        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Booking booking = bookingRepository.findByIdForUpdate(refund.getBooking().getId())
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));

        OffsetDateTime now = OffsetDateTime.now();
        if ("CHECKER".equals(rejectedStage)) {
            refund.setReviewedBy(actor);
            refund.setReviewedAt(now);
            refund.setReviewedComment(rejectionReason);
        } else {
            refund.setAccountingBy(actor);
            refund.setAccountingAt(now);
            refund.setAccountingComment(rejectionReason);
        }

        refund.setStatus(RefundStatus.REJECTED);
        refund.setRejectionReason(rejectionReason);
        refundRequestRepository.save(refund);

        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        notificationService.notifyUser(
                refund.getRequestedBy(),
                NotificationType.REFUND_REJECTED,
                "Yêu cầu hoàn vé bị từ chối",
                "Yêu cầu hoàn vé cho đơn " + booking.getBookingCode() + " đã bị từ chối. Lý do: " + rejectionReason,
                "BOOKING",
                booking.getId().toString(),
                true);
    }
}
