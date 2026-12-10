package com.harrydev.ticket_management_backend.event.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
public class EventRequestDTO {

    @NotBlank
    @Size(max = 255)
    private String title;

    private String description;

    @NotNull
    private Long categoryId;

    @NotNull
    @Size(max = 255)
    private String location;

    @NotNull(message = "INVALID_EVENT_CAPACITY")
    @Positive(message = "INVALID_EVENT_CAPACITY")
    private Integer capacity;

    @NotNull
    @Size(max = 500)
    private String bannerImageUrl;

    @NotNull
    private OffsetDateTime startDatetime;

    @NotNull
    private OffsetDateTime endDatetime;

    @NotNull
    private OffsetDateTime registrationStart;

    @NotNull
    private OffsetDateTime registrationEnd;

    //Hai hàm được Spring gọi tự động khi kiểm tra EventRequestDTO; bạn không cần gọi chúng trực tiếp trong service.
    //Điểm kích hoạt là @Valid trên tham số request trong controller

    //### Kiểm tra thời gian diễn ra event
    @AssertTrue(message = "INVALID_EVENT_DATES")
    public boolean isEventDateRangeValid() {
        return startDatetime == null || endDatetime == null || endDatetime.isAfter(startDatetime);
    }
    // endDatetime.isAfter(startDatetime) kiểm tra thời gian kết thúc có sau thời gian bắt đầu không. - Nếu hai thời điểm bằng nhau hoặc thời gian kết thúc sớm hơn, phương thức trả về false.

    //### Kiểm tra thời gian đăng ký
    @AssertTrue(message = "INVALID_REGISTRATION_DATES")
    public boolean isRegistrationDateRangeValid() {
        return registrationStart == null || registrationEnd == null
                || !registrationEnd.isBefore(registrationStart);
        // kiểm tra thời gian kết thúc đăng ký có trước thời gian bắt đầu không.
    }
}
