package com.harrydev.ticket_management_backend.common.exception;

import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@RestControllerAdvice
@Slf4j

public class GlobalExceptionHandler {

    // @ExceptionHandler(value = RuntimeException.class) //Khi có một exception kiểu
    // RuntimeException ở bất cứ nơi nào trong hệ thống thì đều tập trung về đây và
    // ta sẽ xử lý
    // ResponseEntity<String> handlingRuntimeException(RuntimeException exception){
    // return ResponseEntity.badRequest().body(exception.getMessage());
    // }

    @ExceptionHandler(value = AppException.class)
    ResponseEntity<ApiResponse<Void>> handlingRuntimeException(AppException exception) {
        ErrorCode errorCode = exception.getErrorCode();

        ApiResponse<Void> apiResponse = ApiResponse.<Void>builder()
                .code(errorCode.getCode())
                .message(errorCode.getMessage())
                .build();

        if (errorCode == ErrorCode.DUPLICATE_DATA
                || errorCode == ErrorCode.USERNAME_EXISTED
                || errorCode == ErrorCode.EMAIL_EXISTED
                || errorCode == ErrorCode.CATEGORY_NAME_EXISTED) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(apiResponse);
        }

        return ResponseEntity.badRequest().body(apiResponse);
    }

    // @ExceptionHandler(value = MethodArgumentNotValidException.class)
    // ResponseEntity<String> handlingValidation(MethodArgumentNotValidException
    // exception){
    // return
    // ResponseEntity.badRequest().body(exception.getFieldError().getDefaultMessage());
    // }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handlingValidation(MethodArgumentNotValidException exception) {
        String enumKey = exception.getFieldError().getDefaultMessage();
        ErrorCode errorCode;
        try {
            errorCode = ErrorCode.valueOf(enumKey);
        } catch (IllegalArgumentException e) {
            errorCode = ErrorCode.INVALID_MESSAGE_KEY;
        }

        ApiResponse<Void> apiResponse = ApiResponse.<Void>builder()
                .code(errorCode.getCode())
                .message(errorCode.getMessage())
                .build();

        return ResponseEntity.badRequest().body(apiResponse);
    }

    //Bắt lỗi ràng buộc DB để dự phòng
    //Kiểm tra trước không loại bỏ hoàn toàn lỗi trùng: hai request đồng thời có thể cùng vượt qua bước kiểm tra.
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiResponse<Void>> handlingDataIntegrityViolation(
            DataIntegrityViolationException exception) {

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .code(ErrorCode.DUPLICATE_DATA.getCode())
                .message(ErrorCode.DUPLICATE_DATA.getMessage())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    // Cấu hình để nhận các Exception không thuộc các loại trên
    @ExceptionHandler(value = Exception.class)
    ResponseEntity<ApiResponse<Void>> handlingUncategorizedException(Exception exception) {
        log.error("Lỗi không được xử lý khi gọi API", exception);

        ApiResponse<Void> apiResponse = ApiResponse.<Void>builder()
                .code(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode())
                .message(ErrorCode.UNCATEGORIZED_EXCEPTION.getMessage())
                .build();
        return ResponseEntity.badRequest().body(apiResponse);
    }

}
