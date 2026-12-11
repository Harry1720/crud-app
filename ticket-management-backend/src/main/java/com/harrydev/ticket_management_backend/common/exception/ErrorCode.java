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
    ROLE_CHANGE_NOT_ALLOWED(1014, "Không thể thay đổi role này"),
    KEYCLOAK_USER_NOT_FOUND(1015, "Không tìm thấy user Keycloak liên kết hoặc service account không có quyền xem user; kiểm tra realm, keycloakId và quyền view."),
    OIDC_EMAIL_REQUIRED(1016, "Identity Provider phải cung cấp email đã xác minh để tạo hồ sơ ứng dụng."),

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
    INVALID_TICKET_STATUS(1117, "Trạng thái hạng vé không hợp lệ"),

    BOOKING_NOT_FOUND(1200, "Không tìm thấy đơn đặt vé"),
    INVALID_BOOKING_EVENT(1201, "Event không được để trống"),
    INVALID_BOOKING_ITEMS(1202, "Danh sách vé đặt không được để trống"),
    INVALID_BOOKING_TICKET_ID(1203, "Hạng vé không được để trống"),
    INVALID_BOOKING_QUANTITY(1204, "Số lượng vé đặt phải lớn hơn 0"),
    DUPLICATE_BOOKING_TICKET(1205, "Không được trùng hạng vé trong cùng một đơn đặt vé"),
    EVENT_NOT_AVAILABLE_FOR_BOOKING(1206, "Event hiện không mở đặt vé"),
    EVENT_REGISTRATION_CLOSED(1207, "Event chưa mở hoặc đã hết thời gian đăng ký"),
    TICKET_NOT_IN_EVENT(1208, "Hạng vé không thuộc event đã chọn"),
    TICKET_NOT_ON_SALE(1209, "Hạng vé chưa mở bán hoặc đã hết thời gian mở bán"),
    EXCEED_MAX_PER_BOOKING(1210, "Số lượng vé vượt quá giới hạn cho phép mỗi đơn"),
    TICKET_OUT_OF_STOCK(1211, "Số lượng vé còn lại không đủ"),
    BOOKING_INVALID_STATUS(1212, "Trạng thái đơn đặt vé không hợp lệ cho thao tác này"),
    BOOKING_EXPIRED(1213, "Đơn đặt vé đã hết hạn thanh toán"),
    BOOKING_CANNOT_CANCEL(1214, "Chỉ có thể hủy đơn đặt vé đang ở trạng thái chờ thanh toán"),
    INVALID_PAYMENT_METHOD(1215, "Phương thức thanh toán không hợp lệ"),
    INVALID_CANCEL_REASON(1216, "Lý do hủy tối đa 500 ký tự"),
    BOOKING_USER_INACTIVE(1217, "Tài khoản người dùng đang bị khóa, không thể đặt vé"),
    INVALID_REQUEST_BODY(1218, "Dữ liệu yêu cầu không hợp lệ"),
    EVENT_TICKET_CAPACITY_EXCEEDED(1219, "Tổng số lượng hạng vé vượt quá sức chứa của sự kiện"),
    INVALID_EVENT_CAPACITY(1120, "Sức chứa sự kiện phải lớn hơn 0"),

    WORKFLOW_TASK_NOT_FOUND(1300, "Không tìm thấy tác vụ duyệt đang chờ xử lý cho event này"),
    SELF_APPROVAL_NOT_ALLOWED(1301, "Người tạo event không được phép tự duyệt hoặc từ chối event của chính mình"),

    NOTIFICATION_NOT_FOUND(1400, "Không tìm thấy thông báo"),
    EVENT_MEDIA_NOT_FOUND(1401, "Không tìm thấy ảnh hoặc tài liệu sự kiện"),
    EMPTY_DOCUMENT(1402, "Vui lòng chọn tệp tài liệu để tải lên"),
    OVER_SIZE_DOCUMENT(1403, "Tài liệu không được lớn hơn 5 MB"),
    INVALID_EVENT_CANCEL_REASON(1404, "Lý do hủy sự kiện không được để trống và tối đa 500 ký tự"),
    EVENT_CANNOT_CANCEL(1405, "Trạng thái sự kiện hiện tại không cho phép hủy"),

    REFUND_NOT_FOUND(1500, "Không tìm thấy yêu cầu hoàn vé"),
    REFUND_NOT_ALLOWED(1501, "Chỉ có thể yêu cầu hoàn vé cho đơn đặt vé đã xác nhận"),
    REFUND_ALREADY_EXISTS(1502, "Đơn đặt vé này đã có yêu cầu hoàn vé đang xử lý hoặc đã hoàn tất"),
    INVALID_REFUND_REASON(1503, "Lý do hoàn vé không được để trống và tối đa 1000 ký tự"),
    REFUND_INVALID_STATUS(1504, "Trạng thái yêu cầu hoàn vé không hợp lệ cho thao tác này");

    private int code;
    private String message;

    private ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

}
