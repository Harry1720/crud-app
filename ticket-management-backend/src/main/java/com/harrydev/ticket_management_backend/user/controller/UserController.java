package com.harrydev.ticket_management_backend.user.controller;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import com.harrydev.ticket_management_backend.user.dto.request.CreateUserRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.request.UpdateUserRequestDTO;
import com.harrydev.ticket_management_backend.user.dto.response.UserResponse;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.service.UserService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import lombok.experimental.FieldDefaults;

import org.springframework.http.MediaType;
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

    @GetMapping
    public List<User> getUsers() {
        return userService.getUsers();
    }

    @GetMapping("/{userId}")
    public UserResponse getUser(@PathVariable UUID userId) {
        return userService.getUser(userId);
    }

    @PutMapping("/{userId}")
    public ApiResponse<UserResponse> updateUser(@PathVariable UUID userId,
            @RequestBody @Valid UpdateUserRequestDTO request) {
        return ApiResponse.<UserResponse>builder()
                .code(2001)
                .message("Cập nhật user thành công")
                .result(userService.updateUser(userId, request))
                .build();
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<UserResponse> deleteUser(@PathVariable UUID userId) {
        return ApiResponse.<UserResponse>builder()
                .code(2002)
                .message("Xóa người dùng thành công")
                .result(userService.softDeleteUser(userId))
                .build();
    }

    @PostMapping(value = "/{userId}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserResponse> uploadAvatar(@PathVariable UUID userId, @RequestPart("file") MultipartFile file) {
        return ApiResponse.<UserResponse>builder().code(2003).message("Tải ảnh đại diện thành công")
                .result(userService.uploadAvatar(userId, file)).build();
    }

    @PatchMapping("/{userId}/updateStatus")
    public ApiResponse<UserResponse> updateUserStatus(@PathVariable UUID userId,
            @RequestBody UpdateUserRequestDTO request) {
        return ApiResponse.<UserResponse>builder().code(2004).message("Cập nhật trạng thái người dùng thành công")
                .result(userService.updateUserStatus(userId, request.getStatus())).build();
    }
}
