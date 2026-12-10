package com.harrydev.ticket_management_backend.auth.service;

import com.harrydev.ticket_management_backend.auth.dto.request.IntrospectRequest;
import com.harrydev.ticket_management_backend.auth.dto.response.IntrospectResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class AuthenticationService {

    JwtDecoder jwtDecoder;

    public IntrospectResponse introspect(IntrospectRequest request) {
        try {
            jwtDecoder.decode(request.getToken());
            return IntrospectResponse.builder().valid(true).build();
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT không hợp lệ: {}", e.getMessage());
            return IntrospectResponse.builder().valid(false).build();
        }
    }
}
