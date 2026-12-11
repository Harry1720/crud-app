package com.harrydev.ticket_management_backend.user.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.user.dto.request.CreateUserRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.request.UpdateCurrentUserProfileRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.request.UpdateUserRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.request.UpdateUserStatusRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.response.UserResponse;
import com.harrydev.ticket_management_backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import lombok.experimental.FieldDefaults;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users") // Khai báo cái này thì các phương thức ở dưới không cần khai báo enpoint nữa,
                              // chỉ viết phương thức
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)

public class UserController {
    UserService userService;

    @PostMapping
    public ApiResponse<UserResponse> createUser(@RequestBody @Valid CreateUserRequestDTO request) {
        return ApiResponse.<UserResponse>builder()
                .code(2000)
                .message("Thêm user thành công")
                .result(userService.createUser(request))
                .build();
    }

    @PostMapping("/me")
    public ApiResponse<UserResponse> syncCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<UserResponse>builder()
                .code(2000)
                .message("Hồ sơ người dùng đã được đồng bộ")
                .result(userService.syncCurrentUser(jwt))
                .build();
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<UserResponse>builder()
                .code(2000)
                .message("Lấy hồ sơ người dùng thành công")
                .result(userService.getCurrentUser(jwt))
                .build();
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateCurrentUser(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody @Valid UpdateCurrentUserProfileRequestDTO request) {
        return ApiResponse.<UserResponse>builder()
                .code(2001)
                .message("Cập nhật hồ sơ thành công")
                .result(userService.updateCurrentUser(jwt, request))
                .build();
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserResponse> uploadCurrentUserAvatar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file) {
        return ApiResponse.<UserResponse>builder()
                .code(2003)
                .message("Tải ảnh đại diện thành công")
                .result(userService.uploadCurrentUserAvatar(jwt, file))
                .build();
    }

    @GetMapping
    public List<UserResponse> getUsers() {
        return userService.getUsers();
    }

    @GetMapping("/{userId:[0-9a-fA-F-]+}")
    public UserResponse getUser(@PathVariable UUID userId) {
        return userService.getUser(userId);
    }

    @PutMapping("/{userId:[0-9a-fA-F-]+}")
    public ApiResponse<UserResponse> updateUser(@PathVariable UUID userId,
            @RequestBody @Valid UpdateUserRequestDTO request) {
        return ApiResponse.<UserResponse>builder()
                .code(2001)
                .message("Cập nhật user thành công")
                .result(userService.updateUser(userId, request))
                .build();
    }

    @DeleteMapping("/{userId:[0-9a-fA-F-]+}")
    public ApiResponse<UserResponse> deleteUser(@PathVariable UUID userId) {
        return ApiResponse.<UserResponse>builder()
                .code(2002)
                .message("Xóa người dùng thành công")
                .result(userService.softDeleteUser(userId))
                .build();
    }

    @PostMapping(value = "/{userId:[0-9a-fA-F-]+}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserResponse> uploadAvatar(@PathVariable UUID userId, @RequestPart("file") MultipartFile file) {
        return ApiResponse.<UserResponse>builder().code(2003).message("Tải ảnh đại diện thành công")
                .result(userService.uploadAvatar(userId, file)).build();
    }

    @PatchMapping({"/{userId:[0-9a-fA-F-]+}/updateStatus", "/{userId:[0-9a-fA-F-]+}/status"})
    public ApiResponse<UserResponse> updateUserStatus(@PathVariable UUID userId,
            @RequestBody @Valid UpdateUserStatusRequestDTO request) {
        return ApiResponse.<UserResponse>builder().code(2004).message("Cập nhật trạng thái người dùng thành công")
                .result(userService.updateUserStatus(userId, request.getStatus())).build();
    }
}
