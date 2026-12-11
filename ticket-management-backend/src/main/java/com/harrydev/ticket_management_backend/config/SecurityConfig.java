package com.harrydev.ticket_management_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.Arrays;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origins:http://localhost:4200}")
    private String corsOrigins;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // Kích hoạt CORS
                .csrf(csrf -> csrf.disable()) // Tắt CSRF vì đây là REST API
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/camunda/**").hasRole("ADMIN")
                        // Angular must use Spring REST endpoints, never the Camunda engine API.
                        .requestMatchers("/api/engine/engine/**").denyAll()
                        // Đăng ký tài khoản do Keycloak xử lý; mọi API quản lý user đều cần ADMIN.
                        .requestMatchers("/api/users/me", "/api/users/me/**").authenticated()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/public/events", "/api/public/events/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Các route đã có kiểm tra quyền sở hữu trong MakerEventService.
                        .requestMatchers("/api/events/**").hasRole("MAKER")
                        // Checker cần đọc hàng chờ và hoàn tất task của quy trình duyệt.
                        .requestMatchers("/api/checker/**").hasRole("CHECKER")
                        .requestMatchers("/api/ticket/manage/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/ticket/*/ticket", "/api/ticket/*").permitAll()
                        // CRUD hạng vé được quản trị bởi Admin trong giao diện hiện có.
                        .requestMatchers("/api/ticket/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/categories/manage").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/categories/review").hasAnyRole("CHECKER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/categories").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                        .requestMatchers("/api/categories/**").hasRole("ADMIN")
                        .requestMatchers("/api/bookings/*/refund-request").hasRole("CUSTOMER")
                        .requestMatchers("/api/bookings/**").hasRole("CUSTOMER")
                        .requestMatchers("/api/refunds/my").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.GET, "/api/refunds").hasRole("ADMIN")
                        .requestMatchers("/api/refunds/**").hasAnyRole("CHECKER", "ADMIN")
                        .requestMatchers("/api/notifications/**").authenticated()
                        .requestMatchers("/api/dashboard/**", "/api/reports/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // Kích hoạt OAuth2 Resource Server dùng JWT
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopesConverter = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>(scopesConverter.convert(jwt));
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");

            if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
                roles.stream()
                        .filter(String.class::isInstance)
                        .map(String.class::cast)
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                        .forEach(authorities::add);
            }

            return authorities;
        });

        return converter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(corsOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));

        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
