package com.harrydev.ticket_management_backend.booking.controller;

import com.harrydev.ticket_management_backend.booking.dto.request.CancelBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.request.CreateBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.request.PayBookingRequestDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.BookingResponseDTO;
import com.harrydev.ticket_management_backend.booking.dto.response.IssuedTicketResponseDTO;
import com.harrydev.ticket_management_backend.booking.service.BookingService;
import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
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
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BookingController {

    BookingService bookingService;

    @PostMapping
    public ApiResponse<BookingResponseDTO> createBooking(
            @RequestBody @Valid CreateBookingRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<BookingResponseDTO>builder()
                .code(2000)
                .message("Đặt vé thành công, vui lòng thanh toán trong vòng 15 phút")
                .result(bookingService.createBooking(request, jwt))
                .build();
    }

    @GetMapping("/my-bookings")
    public ApiResponse<List<BookingResponseDTO>> getMyBookings(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<BookingResponseDTO>>builder()
                .code(2004)
                .message("Lấy danh sách đơn đặt vé thành công")
                .result(bookingService.getMyBookings(jwt))
                .build();
    }

    @GetMapping("/{bookingId}")
    public ApiResponse<BookingResponseDTO> getBookingDetail(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<BookingResponseDTO>builder()
                .code(2005)
                .message("Lấy chi tiết đơn đặt vé thành công")
                .result(bookingService.getBookingDetail(bookingId, jwt))
                .build();
    }

    @GetMapping("/{bookingId}/tickets")
    public ApiResponse<List<IssuedTicketResponseDTO>> getBookingTickets(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<List<IssuedTicketResponseDTO>>builder()
                .code(2006)
                .message("Lấy danh sách vé đã phát hành thành công")
                .result(bookingService.getBookingTickets(bookingId, jwt))
                .build();
    }

    @PostMapping("/{bookingId}/pay")
    public ApiResponse<BookingResponseDTO> payBooking(
            @PathVariable UUID bookingId,
            @RequestBody @Valid PayBookingRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<BookingResponseDTO>builder()
                .code(2001)
                .message("Thanh toán đơn đặt vé thành công")
                .result(bookingService.payBooking(bookingId, request, jwt))
                .build();
    }

    @PostMapping("/{bookingId}/cancel")
    public ApiResponse<BookingResponseDTO> cancelBooking(
            @PathVariable UUID bookingId,
            @RequestBody(required = false) @Valid CancelBookingRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.<BookingResponseDTO>builder()
                .code(2002)
                .message("Hủy đơn đặt vé thành công")
                .result(bookingService.cancelBooking(bookingId, request, jwt))
                .build();
    }
}
