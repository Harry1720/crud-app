package com.harrydev.ticket_management_backend.refund.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.refund.dto.request.CreateRefundRequestDTO;
import com.harrydev.ticket_management_backend.refund.dto.request.RefundDecisionRequestDTO;
import com.harrydev.ticket_management_backend.refund.dto.request.RejectRefundRequestDTO;
import com.harrydev.ticket_management_backend.refund.dto.response.RefundResponseDTO;
import com.harrydev.ticket_management_backend.refund.service.RefundService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RefundController {

    RefundService refundService;

    @PostMapping("/bookings/{bookingId}/refund-request")
    public ApiResponse<RefundResponseDTO> requestRefund(
            @PathVariable UUID bookingId,
            @RequestBody @Valid CreateRefundRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<RefundResponseDTO>builder()
                .code(2000)
                .message("Đã gửi yêu cầu hoàn vé")
                .result(refundService.requestRefund(bookingId, request.getReason(), jwt))
                .build();
    }

    @GetMapping("/refunds/my")
    public ApiResponse<List<RefundResponseDTO>> getMyRefunds(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<RefundResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách yêu cầu hoàn vé thành công")
                .result(refundService.getMyRefunds(jwt))
                .build();
    }

    @GetMapping("/refunds/pending")
    public ApiResponse<List<RefundResponseDTO>> getPendingRefunds(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<RefundResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách yêu cầu hoàn vé chờ xử lý thành công")
                .result(refundService.getPendingRefunds(jwt))
                .build();
    }

    @GetMapping("/refunds")
    public ApiResponse<List<RefundResponseDTO>> getAllRefunds() {
        return ApiResponse.<List<RefundResponseDTO>>builder()
                .code(2000)
                .message("Lấy toàn bộ yêu cầu hoàn vé thành công")
                .result(refundService.getAllRefunds())
                .build();
    }

    @PostMapping("/refunds/{refundId}/approve")
    public ApiResponse<RefundResponseDTO> approveRefund(
            @PathVariable UUID refundId,
            @RequestBody(required = false) @Valid RefundDecisionRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<RefundResponseDTO>builder()
                .code(2001)
                .message("Đã duyệt yêu cầu hoàn vé")
                .result(refundService.approveRefund(refundId, request != null ? request.getComment() : null, jwt))
                .build();
    }

    @PostMapping("/refunds/{refundId}/reject")
    public ApiResponse<RefundResponseDTO> rejectRefund(
            @PathVariable UUID refundId,
            @RequestBody @Valid RejectRefundRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<RefundResponseDTO>builder()
                .code(2002)
                .message("Đã từ chối yêu cầu hoàn vé")
                .result(refundService.rejectRefund(refundId, request.getReason(), jwt))
                .build();
    }
}
