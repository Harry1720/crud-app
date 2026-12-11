package com.harrydev.ticket_management_backend.refund.service;

import com.harrydev.ticket_management_backend.booking.entity.Booking;
import com.harrydev.ticket_management_backend.booking.entity.BookingStatus;
import com.harrydev.ticket_management_backend.booking.repository.BookingRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.refund.dto.response.RefundResponseDTO;
import com.harrydev.ticket_management_backend.refund.entity.RefundRequest;
import com.harrydev.ticket_management_backend.refund.entity.RefundStatus;
import com.harrydev.ticket_management_backend.refund.repository.RefundRequestRepository;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;
import com.harrydev.ticket_management_backend.user.service.UserService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.task.Task;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RefundService {

    public static final String PROCESS_KEY = "refund_process";
    private static final List<RefundStatus> BLOCKING_STATUSES = List.of(
            RefundStatus.PENDING_REVIEW,
            RefundStatus.PENDING_ACCOUNTING,
            RefundStatus.REFUNDED);

    RefundRequestRepository refundRequestRepository;
    BookingRepository bookingRepository;
    UserRepository userRepository;
    UserService userService;
    RuntimeService runtimeService;
    TaskService taskService;

    @Transactional
    public RefundResponseDTO requestRefund(UUID bookingId, String reason, Jwt jwt) {
        User customer = findOrSyncUser(jwt);
        Booking booking = bookingRepository.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new AppException(ErrorCode.BOOKING_NOT_FOUND));
        if (!booking.getUser().getId().equals(customer.getId())) {
            throw new AppException(ErrorCode.BOOKING_NOT_FOUND);
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new AppException(ErrorCode.REFUND_NOT_ALLOWED);
        }
        if (refundRequestRepository.existsByBooking_IdAndStatusIn(bookingId, BLOCKING_STATUSES)) {
            throw new AppException(ErrorCode.REFUND_ALREADY_EXISTS);
        }

        RefundRequest saved = createAndStartRefundProcess(booking, customer, reason.trim());
        return toDto(refundRequestRepository.findWithDetailsById(saved.getId()).orElse(saved));
    }

    @Transactional
    public void createAutoRefundForCancelledEvent(Booking booking, String reason) {
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            return;
        }
        if (refundRequestRepository.existsByBooking_IdAndStatusIn(booking.getId(), BLOCKING_STATUSES)) {
            return;
        }
        createAndStartRefundProcess(booking, booking.getUser(), reason);
    }

    private RefundRequest createAndStartRefundProcess(Booking booking, User requestedBy, String reason) {
        RefundRequest refund = new RefundRequest();
        refund.setBooking(booking);
        refund.setRequestedBy(requestedBy);
        refund.setReason(reason);
        refund.setRefundAmount(booking.getTotalAmount());
        refund.setStatus(RefundStatus.PENDING_REVIEW);
        RefundRequest saved = refundRequestRepository.saveAndFlush(refund);

        runtimeService.startProcessInstanceByKey(
                PROCESS_KEY,
                saved.getId().toString(),
                Map.of("refundId", saved.getId().toString()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<RefundResponseDTO> getMyRefunds(Jwt jwt) {
        User customer = findOrSyncUser(jwt);
        return refundRequestRepository.findAllByRequestedBy_IdOrderByCreatedAtDesc(customer.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RefundResponseDTO> getPendingRefunds(Jwt jwt) {
        boolean isChecker = hasRole(jwt, "CHECKER");
        boolean isAdmin = hasRole(jwt, "ADMIN");
        List<RefundStatus> statuses = new ArrayList<>();
        if (isChecker) {
            statuses.add(RefundStatus.PENDING_REVIEW);
        }
        if (isAdmin) {
            statuses.add(RefundStatus.PENDING_ACCOUNTING);
        }
        if (statuses.isEmpty()) {
            return List.of();
        }
        return refundRequestRepository.findAllByStatusInOrderByCreatedAtDesc(statuses)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RefundResponseDTO> getAllRefunds() {
        return refundRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public RefundResponseDTO approveRefund(UUID refundId, String comment, Jwt jwt) {
        User actor = findOrSyncUser(jwt);
        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));

        String normalizedComment = (comment != null && !comment.isBlank()) ? comment.trim() : null;
        Map<String, Object> variables = new HashMap<>();
        variables.put("actorId", actor.getId().toString());
        variables.put("comment", normalizedComment);

        if (refund.getStatus() == RefundStatus.PENDING_REVIEW) {
            ensureRole(jwt, "CHECKER");
            variables.put("csApproved", true);
        } else if (refund.getStatus() == RefundStatus.PENDING_ACCOUNTING) {
            ensureRole(jwt, "ADMIN");
            variables.put("accountingApproved", true);
        } else {
            throw new AppException(ErrorCode.REFUND_INVALID_STATUS);
        }

        completeActiveRefundTask(refundId, variables);
        return toDto(refundRequestRepository.findWithDetailsById(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND)));
    }

    @Transactional
    public RefundResponseDTO rejectRefund(UUID refundId, String reason, Jwt jwt) {
        User actor = findOrSyncUser(jwt);
        RefundRequest refund = refundRequestRepository.findByIdForUpdate(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND));

        Map<String, Object> variables = new HashMap<>();
        variables.put("actorId", actor.getId().toString());
        variables.put("rejectionReason", reason.trim());

        if (refund.getStatus() == RefundStatus.PENDING_REVIEW) {
            ensureRole(jwt, "CHECKER");
            variables.put("csApproved", false);
            variables.put("rejectedStage", "CHECKER");
        } else if (refund.getStatus() == RefundStatus.PENDING_ACCOUNTING) {
            ensureRole(jwt, "ADMIN");
            variables.put("accountingApproved", false);
            variables.put("rejectedStage", "ADMIN");
        } else {
            throw new AppException(ErrorCode.REFUND_INVALID_STATUS);
        }

        completeActiveRefundTask(refundId, variables);
        return toDto(refundRequestRepository.findWithDetailsById(refundId)
                .orElseThrow(() -> new AppException(ErrorCode.REFUND_NOT_FOUND)));
    }

    private void completeActiveRefundTask(UUID refundId, Map<String, Object> variables) {
        Task task = taskService.createTaskQuery()
                .processDefinitionKey(PROCESS_KEY)
                .processInstanceBusinessKey(refundId.toString())
                .active()
                .singleResult();
        if (task == null) {
            throw new AppException(ErrorCode.WORKFLOW_TASK_NOT_FOUND);
        }
        taskService.complete(task.getId(), variables);
    }

    private User findOrSyncUser(Jwt jwt) {
        return userRepository.findByKeycloakId(jwt.getSubject())
                .orElseGet(() -> {
                    userService.syncCurrentUser(jwt);
                    return userRepository.findByKeycloakId(jwt.getSubject())
                            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
                });
    }

    private void ensureRole(Jwt jwt, String requiredRole) {
        if (!hasRole(jwt, requiredRole)) {
            throw new AccessDeniedException("Không có quyền thực hiện bước duyệt hoàn vé này");
        }
    }

    private boolean hasRole(Jwt jwt, String role) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
            return roles.stream().anyMatch(r -> role.equals(r));
        }
        return false;
    }

    private RefundResponseDTO toDto(RefundRequest refund) {
        return RefundResponseDTO.builder()
                .id(refund.getId())
                .bookingId(refund.getBooking().getId())
                .bookingCode(refund.getBooking().getBookingCode())
                .eventId(refund.getBooking().getEvent().getId())
                .eventTitle(refund.getBooking().getEvent().getTitle())
                .requestedById(refund.getRequestedBy().getId())
                .requestedByName(formatName(refund.getRequestedBy()))
                .requestedByEmail(refund.getRequestedBy().getEmail())
                .reason(refund.getReason())
                .refundAmount(refund.getRefundAmount())
                .status(refund.getStatus())
                .reviewedByName(refund.getReviewedBy() != null ? formatName(refund.getReviewedBy()) : null)
                .reviewedAt(refund.getReviewedAt())
                .reviewedComment(refund.getReviewedComment())
                .accountingByName(refund.getAccountingBy() != null ? formatName(refund.getAccountingBy()) : null)
                .accountingAt(refund.getAccountingAt())
                .accountingComment(refund.getAccountingComment())
                .rejectionReason(refund.getRejectionReason())
                .processInstanceId(refund.getProcessInstanceId())
                .createdAt(refund.getCreatedAt())
                .updatedAt(refund.getUpdatedAt())
                .build();
    }

    private String formatName(User user) {
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
