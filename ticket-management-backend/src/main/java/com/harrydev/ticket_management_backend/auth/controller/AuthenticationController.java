package com.harrydev.ticket_management_backend.auth.controller;

import com.harrydev.ticket_management_backend.auth.dto.request.IntrospectRequest;
import com.harrydev.ticket_management_backend.auth.dto.response.IntrospectResponse;
import com.harrydev.ticket_management_backend.auth.service.AuthenticationService;
import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationController {

    AuthenticationService authenticationService;

    @PostMapping("/introspect")
    ApiResponse<IntrospectResponse> introspect(@RequestBody IntrospectRequest request) {
        IntrospectResponse result = authenticationService.introspect(request);

        return ApiResponse.<IntrospectResponse>builder()
                .result(result)
                .code(2000)
                .message(result.isValid() ? "Token hợp lệ" : "Token không hợp lệ hoặc đã hết hạn")
                .build();
    }
}
