package com.harrydev.ticket_management_backend.common.exception;

import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Getter
public enum ErrorCode {
    INVALID_MESSAGE_KEY(1000, "Invalid message key"),

    USERNAME_EXISTED(1001, "Username existed."),
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error"),
    USER_NOT_FOUND(1002, "User not found"),
    INVALID_USERNAME(1003, "Username must be at least 3 characters"),
    INVALID_PASSWORD(1004, "Password must be at least 8 characters"),

    INVALID_PHONE_NUMBER(1009, "Số điện thoại không đúng định dạng"),

    UNAUTHENTICATED(1005, "Authentication failed"),

    EMAIL_EXISTED(1007, "Email đã được sử dụng"),

    DUPLICATE_DATA(1008, "Username hoặc email đã được sử dụng"),

    INVALID_STAFF_ROLE(1010, "Role nhân viên chỉ được là MAKER hoặc CHECKER"),

    EMPTY_IMAGE(1011, "Vui lòng chọn ảnh để upload"),
    OVER_SIZE_IMAGE(1012, "Ảnh không được lớn hơn 5 MB"),
    NON_IMAGE(1013, "File phải là ảnh"),

    EVENT_NOT_FOUND(1100, "Không tìm thấy event"),
    CATEGORY_NOT_FOUND(1101, "Không tìm thấy danh mục"),
    CATEGORY_INACTIVE(1102, "Danh mục đang bị ẩn, không thể dùng cho event"),
    CATEGORY_NAME_EXISTED(1106, "Tên category đã tồn tại"),
    EVENT_NOT_EDITABLE(1103, "Trạng thái hiện tại không cho phép sửa hoặc xóa event"),
    INVALID_REJECTION_COMMENT(1107, "Lý do từ chối không được để trống và tối đa 1000 ký tự"),
    INVALID_EVENT_DATES(1104, "Thời gian kết thúc phải sau thời gian bắt đầu"),
    INVALID_REGISTRATION_DATES(1105, "Thời gian kết thúc đăng ký phải bằng hoặc sau thời gian bắt đầu đăng ký"),
    INVALID_TICKET_ID(1108, "Không tìm thấy loại vé"),

    TICKET_NAME_EXISTED(1109, "Tên hạng vé đã tồn tại"),
    TICKET_NOT_FOUND(1110, "Không tìm thấy hạng vé"),
    INVALID_TICKET_NAME(1111, "Tên hạng vé không được để trống và tối đa 255 ký tự"),
    INVALID_TICKET_PRICE(1112, "Giá vé phải lớn hơn hoặc bằng 0"),
    INVALID_TICKET_QUANTITY(1113, "Số lượng vé phải hợp lệ và không âm"),
    INVALID_TICKET_INVENTORY(1114, "Số vé đã bán và đang giữ không được vượt quá tổng số lượng"),
    INVALID_TICKET_MAX_PER_BOOKING(1115, "Số vé tối đa mỗi đơn phải lớn hơn 0 và không vượt tổng số vé"),
    INVALID_TICKET_SALE_DATES(1116, "Thời gian kết thúc mở bán phải sau thời gian bắt đầu"),
    INVALID_TICKET_STATUS(1117, "Trạng thái hạng vé không hợp lệ");

    private int code;
    private String message;

    private ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

}
