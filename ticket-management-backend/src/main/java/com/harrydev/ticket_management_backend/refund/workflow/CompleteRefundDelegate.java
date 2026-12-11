package com.harrydev.ticket_management_backend.refund.workflow;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingItem;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.entity.IssuedTicket;
import com.harrydev.ticket_management_backend.booking.entity.IssuedTicketStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.booking.repository.IssuedTicketRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import com.harrydev.ticket_management_backend.refund.entity.RefundRequest;
import com.harrydev.ticket_management_backend.refund.entity.RefundStatus;
import com.harrydev.ticket_management_backend.refund.repository.RefundRequestRepository;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Component("completeRefundDelegate")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CompleteRefundDelegate implements JavaDelegate {

    RefundRequestRepository refundRequestRepository;
    BookingRepository bookingRepository;
    IssuedTicketRepository issuedTicketRepository;
    TicketRepository ticketRepository;
    UserRepository userRepository;
    NotificationService notificationService;

    @Override
    public void execute(DelegateExecution execution) {
        UUID refundId = UUID.fromString((String) execution.getVariable("refundId"));
        UUID actorId = UUID.fromString((String) execution.getVariable("actorId"));
        String comment = (String) execution.getVariable("comment");

        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));
        User admin = userRepository.findById(actorId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Booking booking = bookingRepository.findByIdForUpdate(refund.getBooking().getId())
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));

        List<BookingItem> sortedItems = booking.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getTicket().getId()))
                .toList();
        for (BookingItem item : sortedItems) {
            ticketRepository.releaseSoldTickets(item.getTicket().getId(), item.getQuantity());
        }

        List<IssuedTicket> issuedTickets = issuedTicketRepository
                .findAllByBookingItem_Booking_IdOrderByCreatedAtAsc(booking.getId());
        for (IssuedTicket ticket : issuedTickets) {
            ticket.setStatus(IssuedTicketStatus.REFUNDED);
        }
        issuedTicketRepository.saveAll(issuedTickets);

        booking.setStatus(BookingStatus.REFUNDED);
        bookingRepository.save(booking);

        refund.setStatus(RefundStatus.REFUNDED);
        refund.setAccountingBy(admin);
        refund.setAccountingAt(OffsetDateTime.now());
        refund.setAccountingComment(comment);
        refundRequestRepository.save(refund);

        notificationService.notifyUser(
                refund.getRequestedBy(),
                NotificationType.REFUND_COMPLETED,
                "Hoàn tiền thành công",
                "Yêu cầu hoàn vé cho đơn " + booking.getBookingCode() + " với số tiền "
                        + refund.getRefundAmount() + "đ đã được hoàn tất.",
                "BOOKING",
                booking.getId().toString(),
                true);
    }
}
