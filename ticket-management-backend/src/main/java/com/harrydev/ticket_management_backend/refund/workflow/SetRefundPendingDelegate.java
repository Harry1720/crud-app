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
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("setRefundPendingDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SetRefundPendingDelegate implements JavaDelegate {

    RefundRequestRepository refundRequestRepository;
    BookingRepository bookingRepository;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        UUID refundId = UUID.fromString((String) execution.getVariable("refundId"));
        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));
        Booking booking = bookingRepository.findByIdForUpdate(refund.getBooking().getId())
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));

        booking.setStatus(BookingStatus.REFUND_PENDING);
        bookingRepository.save(booking);

        refund.setStatus(RefundStatus.PENDING_REVIEW);
        refund.setProcessInstanceId(execution.getProcessInstanceId());
        refundRequestRepository.save(refund);

        notificationService.notifyRole(
                "CHECKER",
                NotificationType.REFUND_REQUESTED,
                "Yêu cầu hoàn vé mới chờ kiểm tra",
                "Đơn " + booking.getBookingCode() + " yêu cầu hoàn tiền (" + refund.getRefundAmount() + "đ).",
                "REFUND",
                refund.getId().toString(),
                false);
    }
}
