package com.harrydev.ticket_management_backend.booking.service;

import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.event.service.EventLifecycleService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Job định kỳ mỗi phút hủy các booking PENDING quá hạn giữ chỗ và hoàn tất booking sau khi sự kiện kết thúc. */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class BookingExpirationScheduler {

    BookingRepository bookingRepository;
    BookingExpirationService bookingExpirationService;
    EventLifecycleService eventLifecycleService;

    @Scheduled(fixedDelay = 60000)
    public void processBookingLifecycle() {
        List<UUID> expiredIds = bookingRepository.findExpiredPendingBookingIds(
                BookingStatus.PENDING, OffsetDateTime.now());

        int expiredCount = 0;
        for (UUID bookingId : expiredIds) {
            try {
                if (bookingExpirationService.expireSingleBooking(bookingId)) {
                    expiredCount++;
                }
            } catch (Exception ex) {
                log.error("Lỗi khi hết hạn bookingId={}", bookingId, ex);
            }
        }

        if (expiredCount > 0) {
            log.info("Đã tự động hủy {} booking quá hạn giữ chỗ", expiredCount);
        }

        try {
            int completedCount = bookingExpirationService.completeFinishedBookings();
            if (completedCount > 0) {
                log.info("Đã chuyển {} booking CONFIRMED sang COMPLETED sau khi sự kiện kết thúc", completedCount);
            }
        } catch (Exception ex) {
            log.error("Lỗi khi cập nhật trạng thái COMPLETED cho booking", ex);
        }

        try {
            int completedEvents = eventLifecycleService.completeFinishedEvents();
            if (completedEvents > 0) {
                log.info("Đã chuyển {} event PUBLISHED sang COMPLETED sau khi kết thúc", completedEvents);
            }
        } catch (Exception ex) {
            log.error("Lỗi khi cập nhật trạng thái COMPLETED cho event", ex);
        }
    }
}
