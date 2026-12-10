package com.harrydev.ticket_management_backend.user.dto.request;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateCurrentUserProfileRequestDTO {

    @NotBlank(message = "Tên không được để trống")
    @Size(max = 50, message = "Tên không được vượt quá 50 ký tự")
    String firstName;

    @NotBlank(message = "Họ không được để trống")
    @Size(max = 50, message = "Họ không được vượt quá 50 ký tự")
    String lastName;

    @Pattern(regexp = "^(0[35789][0-9]{8}|\\+84[35789][0-9]{8})$", message = "INVALID_PHONE_NUMBER")
    String phoneNumber;

    @Past(message = "Ngày sinh phải là một ngày trong quá khứ")
    LocalDate dateOfBirth;

    @Size(max = 30, message = "Giới tính không hợp lệ")
    String gender;
}
