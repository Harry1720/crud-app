package com.harrydev.ticket_management_backend.user.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.user.dto.request.CreateStaffUserRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.request.UpdateUserRoleRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.response.UserResponse;
import com.harrydev.ticket_management_backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffUserController {

    UserService userService;

    @PostMapping
    public ApiResponse<UserResponse> createStaffUser(@RequestBody @Valid CreateStaffUserRequestDTO request) {
        return ApiResponse.<UserResponse>builder()
                .result(userService.createStaffUser(request))
                .code(2000)
                .message("Tạo tài khoản nhân viên thành công")
                .build();
    }

    @PatchMapping("/{userId}/role")
    public ApiResponse<String> updateUserRole(
            @PathVariable UUID userId,
            @RequestBody @Valid UpdateUserRoleRequestDTO request) {
        String role = userService.updateUserRole(userId, request);
        return ApiResponse.<String>builder()
                .result(role)
                .code(2000)
                .message("Cập nhật role thành công")
                .build();
    }
}
