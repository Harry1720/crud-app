package com.harrydev.ticket_management_backend.booking.service;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingItem;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Xử lý hết hạn booking quá 15 phút giữ chỗ và cập nhật booking đã hoàn thành sau sự kiện. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class BookingExpirationService {

    private static final String EXPIRED_CANCEL_REASON = "EXPIRED";

    BookingRepository bookingRepository;
    TicketRepository ticketRepository;
    NotificationService notificationService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean expireSingleBooking(UUID bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId).orElse(null);
        if (booking == null || booking.getStatus() != BookingStatus.PENDING) {
            return false;
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (booking.getExpiresAt().isAfter(now)) {
            return false;
        }

        List<BookingItem> sortedItems = booking.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getTicket().getId()))
                .toList();

        for (BookingItem item : sortedItems) {
            int released = ticketRepository.releaseHeldTickets(item.getTicket().getId(), item.getQuantity());
            if (released == 0) {
                log.warn("Không thể hoàn trả toàn bộ quantityHeld cho ticketId={} trong bookingId={}",
                        item.getTicket().getId(), bookingId);
            }
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason(EXPIRED_CANCEL_REASON);
        bookingRepository.save(booking);
        notificationService.notifyUser(
                booking.getUser(),
                NotificationType.BOOKING_EXPIRED,
                "Đơn đặt vé đã hết hạn giữ chỗ",
                "Đơn đặt vé " + booking.getBookingCode() + " đã quá hạn 15 phút thanh toán và tự động hủy.",
                "BOOKING",
                booking.getId().toString(),
                false);
        return true;
    }

    @Transactional
    public int completeFinishedBookings() {
        return bookingRepository.markConfirmedBookingsCompleted(OffsetDateTime.now());
    }
}
