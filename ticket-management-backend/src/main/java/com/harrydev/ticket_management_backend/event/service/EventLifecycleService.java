package com.harrydev.ticket_management_backend.event.service;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingItem;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.dto.response.EventResponseDTO;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalAction;
import com.harrydev.ticket_management_backend.event.entity.EventApprovalLog;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.mapper.EventMapper;
import com.harrydev.ticket_management_backend.event.repository.EventApprovalLogRepository;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import com.harrydev.ticket_management_backend.refund.service.RefundService;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventLifecycleService {

    EventRepository eventRepository;
    EventApprovalLogRepository eventApprovalLogRepository;
    BookingRepository bookingRepository;
    TicketRepository ticketRepository;
    UserRepository userRepository;
    EventMapper eventMapper;
    RefundService refundService;
    NotificationService notificationService;

    @Transactional
    public EventResponseDTO cancelByMaker(UUID eventId, String reason, String keycloakId) {
        User maker = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        if (!event.getOrganizer().getId().equals(maker.getId())) {
            throw new AppException(ErrorCode.EVENT_NOT_FOUND);
        }
        return cancelEventInternal(event, maker, reason);
    }

    @Transactional
    public EventResponseDTO cancelByAdmin(UUID eventId, String reason, String keycloakId) {
        User admin = findUser(keycloakId);
        Event event = eventRepository.findActiveByIdForUpdate(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        return cancelEventInternal(event, admin, reason);
    }

    private EventResponseDTO cancelEventInternal(Event event, User actor, String reason) {
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new AppException(ErrorCode.EVENT_CANNOT_CANCEL);
        }

        String trimmedReason = reason.trim();
        EventStatus previousStatus = event.getStatus();
        event.setStatus(EventStatus.CANCELLED);
        event.setCancelReason(trimmedReason);
        Event savedEvent = eventRepository.save(event);

        EventApprovalLog log = new EventApprovalLog();
        log.setEvent(savedEvent);
        log.setAction(EventApprovalAction.CANCEL);
        log.setActionBy(actor);
        log.setFromStatus(previousStatus);
        log.setToStatus(EventStatus.CANCELLED);
        log.setComment(trimmedReason);
        eventApprovalLogRepository.save(log);

        // Hủy toàn bộ booking PENDING và trả lại quantityHeld.
        List<Booking> pendingBookings = bookingRepository.findAllByEvent_IdAndStatus(event.getId(), BookingStatus.PENDING);
        for (Booking pending : pendingBookings) {
            List<BookingItem> sortedItems = pending.getItems().stream()
                    .sorted(Comparator.comparing(item -> item.getTicket().getId()))
                    .toList();
            for (BookingItem item : sortedItems) {
                ticketRepository.releaseHeldTickets(item.getTicket().getId(), item.getQuantity());
            }
            pending.setStatus(BookingStatus.CANCELLED);
            pending.setCancelReason("Sự kiện đã bị hủy: " + trimmedReason);
            bookingRepository.save(pending);

            notificationService.notifyUser(
                    pending.getUser(),
                    NotificationType.EVENT_CANCELLED,
                    "Sự kiện đã bị hủy",
                    "Sự kiện \"" + savedEvent.getTitle() + "\" đã bị hủy (" + trimmedReason + "). Đơn chờ thanh toán "
                            + pending.getBookingCode() + " đã được hủy tự động.",
                    "BOOKING",
                    pending.getId().toString(),
                    true);
        }

        // Tạo yêu cầu hoàn vé tự động cho toàn bộ booking CONFIRMED.
        List<Booking> confirmedBookings = bookingRepository.findAllByEvent_IdAndStatus(event.getId(), BookingStatus.CONFIRMED);
        for (Booking confirmed : confirmedBookings) {
            refundService.createAutoRefundForCancelledEvent(
                    confirmed,
                    "Hoàn vé tự động do sự kiện bị hủy: " + trimmedReason);
            notificationService.notifyUser(
                    confirmed.getUser(),
                    NotificationType.EVENT_CANCELLED,
                    "Sự kiện đã bị hủy - Đang xử lý hoàn vé",
                    "Sự kiện \"" + savedEvent.getTitle() + "\" đã bị hủy (" + trimmedReason
                            + "). Hệ thống đã tự động tạo yêu cầu hoàn vé cho đơn " + confirmed.getBookingCode() + ".",
                    "BOOKING",
                    confirmed.getId().toString(),
                    true);
        }

        if (!actor.getId().equals(savedEvent.getOrganizer().getId())) {
            notificationService.notifyUser(
                    savedEvent.getOrganizer(),
                    NotificationType.EVENT_CANCELLED,
                    "Sự kiện của bạn đã bị Admin hủy",
                    "Sự kiện \"" + savedEvent.getTitle() + "\" đã bị hủy với lý do: " + trimmedReason,
                    "EVENT",
                    savedEvent.getId().toString(),
                    true);
        }

        return eventMapper.toEventResponse(savedEvent);
    }

    @Transactional
    public int completeFinishedEvents() {
        return eventRepository.markFinishedEventsCompleted(OffsetDateTime.now());
    }

    private User findUser(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}
