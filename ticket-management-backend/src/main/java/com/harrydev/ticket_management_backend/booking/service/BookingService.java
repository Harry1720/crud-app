package com.harrydev.ticket_management_backend.booking.service;

import com.harrydev.ticket_management_backend.booking.dto.request.BookingItemRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.request.CancelBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.request.CreateBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.request.PayBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.BookingResponseDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.IssuedTicketResponseDTO;
import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingItem;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.entity.IssuedTicket;
import com.harrydev.ticket_management_backend.booking.entity.IssuedTicketStatus;
import com.harrydev.ticket_management_backend.booking.mapper.BookingMapper;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.booking.repository.BookingStatusProjection;
import com.harrydev.ticket_management_backend.booking.repository.IssuedTicketRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.event.entity.Event;
import com.harrydev.ticket_management_backend.event.entity.EventStatus;
import com.harrydev.ticket_management_backend.event.repository.EventRepository;
import com.harrydev.ticket_management_backend.notification.entity.NotificationType;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import com.harrydev.ticket_management_backend.ticket.entity.Ticket;
import com.harrydev.ticket_management_backend.ticket.entity.TicketStatus;
import com.harrydev.ticket_management_backend.ticket.repository.TicketRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.entity.UserStatus;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import com.harrydev.ticket_management_backend.user.service.UserService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Xử lý nghiệp vụ đặt vé, thanh toán mock, hủy đơn và xem vé của Customer. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BookingService {

    private static final long HOLD_DURATION_MINUTES = 15L;
    private static final String DEFAULT_USER_CANCEL_REASON = "Khách hàng hủy đặt vé";
    private static final String CODE_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final DateTimeFormatter CODE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final SecureRandom RANDOM = new SecureRandom();

    BookingRepository bookingRepository;
    IssuedTicketRepository issuedTicketRepository;
    EventRepository eventRepository;
    TicketRepository ticketRepository;
    UserRepository userRepository;
    UserService userService;
    BookingMapper bookingMapper;
    BookingExpirationService bookingExpirationService;
    NotificationService notificationService;

    @Transactional
    public BookingResponseDTO createBooking(CreateBookingRequestDTO request, Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        Event event = findBookableEvent(request.getEventId());

        OffsetDateTime now = OffsetDateTime.now();
        validateEventRegistrationWindow(event, now);

        List<BookingItemRequestDTO> sortedItems = sortAndValidateItems(request.getItems());

        Booking booking = new Booking();
        booking.setBookingCode(generateUniqueBookingCode(now));
        booking.setUser(customer);
        booking.setEvent(event);
        booking.setStatus(BookingStatus.PENDING);
        booking.setExpiresAt(now.plusMinutes(HOLD_DURATION_MINUTES));

        long totalAmount = 0L;
        for (BookingItemRequestDTO itemRequest : sortedItems) {
            Ticket ticket = findBookableTicket(itemRequest.getTicketId(), event.getId(), itemRequest.getQuantity(), now);

            int heldRows = ticketRepository.holdTickets(ticket.getId(), event.getId(), itemRequest.getQuantity());
            if (heldRows == 0) {
                throw new AppException(ErrorCode.TICKET_OUT_OF_STOCK);
            }

            long unitPrice = ticket.getPrice() != null ? ticket.getPrice() : 0L;
            long subtotal = Math.multiplyExact(unitPrice, itemRequest.getQuantity().longValue());
            totalAmount = Math.addExact(totalAmount, subtotal);

            BookingItem bookingItem = new BookingItem();
            bookingItem.setTicket(ticket);
            bookingItem.setQuantity(itemRequest.getQuantity());
            bookingItem.setUnitPrice(unitPrice);
            bookingItem.setSubtotal(subtotal);
            booking.addItem(bookingItem);
        }

        booking.setTotalAmount(totalAmount);
        Booking savedBooking = bookingRepository.save(booking);
        notificationService.notifyUser(
                customer,
                NotificationType.BOOKING_CREATED,
                "Giữ chỗ đặt vé thành công",
                "Đơn đặt vé " + savedBooking.getBookingCode() + " cho sự kiện \"" + event.getTitle()
                        + "\" đang chờ thanh toán trong 15 phút.",
                "BOOKING",
                savedBooking.getId().toString(),
                false);
        return bookingMapper.toBookingResponse(savedBooking);
    }

    @Transactional
    public BookingResponseDTO payBooking(UUID bookingId, PayBookingRequestDTO request, Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        BookingStatusProjection statusInfo = bookingRepository.findStatusProjectionById(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        if (!statusInfo.getUserId().equals(customer.getId())) {
            throw new AppException(ErrorCode.BOOKING_NOT_FOUND);
        }
        if (statusInfo.getStatus() != BookingStatus.PENDING) {
            throw new AppException(ErrorCode.BOOKING_INVALID_STATUS);
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (now.isAfter(statusInfo.getExpiresAt())) {
            bookingExpirationService.expireSingleBooking(bookingId);
            throw new AppException(ErrorCode.BOOKING_EXPIRED);
        }

        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        ensureOwner(booking, customer);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new AppException(ErrorCode.BOOKING_INVALID_STATUS);
        }
        if (now.isAfter(booking.getExpiresAt())) {
            throw new AppException(ErrorCode.BOOKING_EXPIRED);
        }

        Event event = booking.getEvent();
        if (event.getDeletedAt() != null
                || event.getStatus() != EventStatus.PUBLISHED
                || (event.getEndDatetime() != null && now.isAfter(event.getEndDatetime()))) {
            throw new AppException(ErrorCode.EVENT_NOT_AVAILABLE_FOR_BOOKING);
        }

        List<BookingItem> sortedItems = booking.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getTicket().getId()))
                .toList();

        for (BookingItem item : sortedItems) {
            int confirmedRows = ticketRepository.confirmHeldTickets(item.getTicket().getId(), item.getQuantity());
            if (confirmedRows == 0) {
                throw new AppException(ErrorCode.BOOKING_INVALID_STATUS);
            }

            for (int i = 0; i < item.getQuantity(); i++) {
                IssuedTicket issuedTicket = new IssuedTicket();
                issuedTicket.setTicketCode(generateUniqueTicketCode(now));
                issuedTicket.setStatus(IssuedTicketStatus.ISSUED);
                item.addIssuedTicket(issuedTicket);
            }
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPaymentMethod(request.getPaymentMethod());
        booking.setPaidAt(now);

        Booking savedBooking = bookingRepository.save(booking);
        notificationService.notifyUser(
                customer,
                NotificationType.BOOKING_CONFIRMED,
                "Thanh toán & phát hành vé thành công",
                "Đơn đặt vé " + savedBooking.getBookingCode() + " cho sự kiện \"" + event.getTitle()
                        + "\" đã được xác nhận. Vé điện tử của bạn đã sẵn sàng.",
                "BOOKING",
                savedBooking.getId().toString(),
                true);
        return bookingMapper.toBookingResponse(savedBooking);
    }

    @Transactional
    public BookingResponseDTO cancelBooking(UUID bookingId, CancelBookingRequestDTO request, Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        ensureOwner(booking, customer);

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new AppException(ErrorCode.BOOKING_CANNOT_CANCEL);
        }

        List<BookingItem> sortedItems = booking.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getTicket().getId()))
                .toList();

        for (BookingItem item : sortedItems) {
            ticketRepository.releaseHeldTickets(item.getTicket().getId(), item.getQuantity());
        }

        String cancelReason = (request != null && request.getReason() != null && !request.getReason().isBlank())
                ? request.getReason().trim()
                : DEFAULT_USER_CANCEL_REASON;

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason(cancelReason);

        Booking savedBooking = bookingRepository.save(booking);
        notificationService.notifyUser(
                customer,
                NotificationType.BOOKING_CANCELLED,
                "Đã hủy đơn đặt vé",
                "Đơn đặt vé " + savedBooking.getBookingCode() + " đã được hủy.",
                "BOOKING",
                savedBooking.getId().toString(),
                false);
        return bookingMapper.toBookingResponse(savedBooking);
    }

    @Transactional
    public List<BookingResponseDTO> getMyBookings(Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        return bookingMapper.toBookingResponseList(
                bookingRepository.findAllByUser_IdOrderByCreatedAtDesc(customer.getId()));
    }

    @Transactional
    public BookingResponseDTO getBookingDetail(UUID bookingId, Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        ensureOwner(booking, customer);
        return bookingMapper.toBookingResponse(booking);
    }

    @Transactional
    public List<IssuedTicketResponseDTO> getBookingTickets(UUID bookingId, Jwt jwt) {
        User customer = findActiveCustomer(jwt);
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        ensureOwner(booking, customer);

        return bookingMapper.toIssuedTicketResponseList(
                issuedTicketRepository.findAllByBookingItem_Booking_IdOrderByCreatedAtAsc(bookingId));
    }

    private User findActiveCustomer(Jwt jwt) {
        User user = userRepository.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> {
                    userService.syncCurrentUser(jwt);
                    return userRepository.findByKeycloakId(jwt.getSubject())
                            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
                });
        if (user.getDeleteAt() != null) {
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.BOOKING_USER_INACTIVE);
        }
        return user;
    }

    private Event findBookableEvent(UUID eventId) {
        Event event = eventRepository.findByIdAndDeletedAtIsNull(eventId)
                .orElseThrow(() -> new AppException(ErrorCode.EVENT_NOT_FOUND));
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new AppException(ErrorCode.EVENT_NOT_AVAILABLE_FOR_BOOKING);
        }
        return event;
    }

    private void validateEventRegistrationWindow(Event event, OffsetDateTime now) {
        if ((event.getRegistrationStart() != null && now.isBefore(event.getRegistrationStart()))
                || (event.getRegistrationEnd() != null && now.isAfter(event.getRegistrationEnd()))) {
            throw new AppException(ErrorCode.EVENT_REGISTRATION_CLOSED);
        }
        if (event.getEndDatetime() != null && now.isAfter(event.getEndDatetime())) {
            throw new AppException(ErrorCode.EVENT_NOT_AVAILABLE_FOR_BOOKING);
        }
    }

    private List<BookingItemRequestDTO> sortAndValidateItems(List<BookingItemRequestDTO> items) {
        Set<UUID> seenTicketIds = new HashSet<>();
        for (BookingItemRequestDTO item : items) {
            if (!seenTicketIds.add(item.getTicketId())) {
                throw new AppException(ErrorCode.DUPLICATE_BOOKING_TICKET);
            }
        }
        return items.stream()
                .sorted(Comparator.comparing(BookingItemRequestDTO::getTicketId))
                .toList();
    }

    private Ticket findBookableTicket(UUID ticketId, UUID eventId, int quantity, OffsetDateTime now) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new AppException(ErrorCode.TICKET_NOT_FOUND));
        if (ticket.getDeletedAt() != null) {
            throw new AppException(ErrorCode.TICKET_NOT_FOUND);
        }
        if (!ticket.getEvent().getId().equals(eventId)) {
            throw new AppException(ErrorCode.TICKET_NOT_IN_EVENT);
        }
        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new AppException(ErrorCode.TICKET_NOT_ON_SALE);
        }
        if ((ticket.getSaleStartDatetime() != null && now.isBefore(ticket.getSaleStartDatetime()))
                || (ticket.getSaleEndDatetime() != null && now.isAfter(ticket.getSaleEndDatetime()))) {
            throw new AppException(ErrorCode.TICKET_NOT_ON_SALE);
        }
        if (ticket.getMaxPerBooking() > 0 && quantity > ticket.getMaxPerBooking()) {
            throw new AppException(ErrorCode.EXCEED_MAX_PER_BOOKING);
        }
        return ticket;
    }

    private void ensureOwner(Booking booking, User customer) {
        if (!booking.getUser().getId().equals(customer.getId())) {
            throw new AppException(ErrorCode.BOOKING_NOT_FOUND);
        }
    }

    private String generateUniqueBookingCode(OffsetDateTime now) {
        String datePart = CODE_DATE_FORMAT.format(now);
        String code;
        do {
            code = "BK-" + datePart + "-" + randomCode(8);
        } while (bookingRepository.existsByBookingCode(code));
        return code;
    }

    private String generateUniqueTicketCode(OffsetDateTime now) {
        String datePart = CODE_DATE_FORMAT.format(now);
        String code;
        do {
            code = "TK-" + datePart + "-" + randomCode(10);
        } while (issuedTicketRepository.existsByTicketCode(code));
        return code;
    }

    private String randomCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
