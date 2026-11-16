package com.harrydev.ticket_management_backend.user.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateStaffUserRequestDTO extends CreateUserRequestDTO {

    @NotNull(message = "INVALID_STAFF_ROLE")
    StaffRole role;
    // Vai trò của enum StaffRole: StaffRole giới hạn role client được phép gửi trong API này ở MAKER hoặc CHECKER.
    // Khi admin gửi "role": "MAKER", Jackson chuyển chuỗi đó thành StaffRole.MAKER.
    // Service dùng giá trị này để gán role tương ứng cho tài khoản trên Keycloak.
    // @NotNull đảm bảo request không bỏ trống role.
}
