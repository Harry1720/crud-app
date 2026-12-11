package com.harrydev.ticket_management_backend.notification.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.notification.dto.response.NotificationResponseDTO;
import com.harrydev.ticket_management_backend.notification.service.NotificationService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationController {

    NotificationService notificationService;

    @GetMapping
    public ApiResponse<List<NotificationResponseDTO>> getMyNotifications(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<NotificationResponseDTO>>builder()
                .code(2000)
                .message("Lấy danh sách thông báo thành công")
                .result(notificationService.getMyNotifications(jwt))
                .build();
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> getUnreadCount(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<Long>builder()
                .code(2000)
                .message("Lấy số thông báo chưa đọc thành công")
                .result(notificationService.getUnreadCount(jwt))
                .build();
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponseDTO> markAsRead(
            @PathVariable UUID notificationId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<NotificationResponseDTO>builder()
                .code(2001)
                .message("Đã đánh dấu thông báo đã đọc")
                .result(notificationService.markAsRead(notificationId, jwt))
                .build();
    }

    @PatchMapping("/read-all")
    public ApiResponse<Integer> markAllAsRead(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<Integer>builder()
                .code(2001)
                .message("Đã đánh dấu tất cả thông báo đã đọc")
                .result(notificationService.markAllAsRead(jwt))
                .build();
    }
}
