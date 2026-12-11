package com.harrydev.ticket_management_backend.category.controller;

import com.harrydev.ticket_management_backend.category.dto.request.CategoryRequestDTO;
import com.harrydev.ticket_management_backend.category.dto.request.CategoryStatusRequestDTO;
import com.harrydev.ticket_management_backend.category.dto.response.CategoryResponseDTO;
import com.harrydev.ticket_management_backend.category.dto.response.CategoryImportResultDTO;
import com.harrydev.ticket_management_backend.category.service.CategoryService;
import com.harrydev.ticket_management_backend.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CategoryController {

    CategoryService categoryService;

    /**
     * Lấy các category ACTIVE, chưa bị xóa mềm, để hiển thị, chọn hoặc lọc event.
     */
    @GetMapping
    public List<CategoryResponseDTO> getActiveCategories() {
        return categoryService.getActiveCategories();
    }

    /** Nhập workbook .xlsx; mọi dòng được validate trước khi lưu bất kỳ danh mục nào. */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<CategoryImportResultDTO>> importCategories(
            @RequestPart("file") MultipartFile file) {
        CategoryImportResultDTO result = categoryService.importCategories(file);
        boolean valid = result.getErrors() == null || result.getErrors().isEmpty();
        ApiResponse<CategoryImportResultDTO> response = ApiResponse.<CategoryImportResultDTO>builder()
                .code(valid ? 2000 : 4001)
                .message(valid ? "Đã nhập " + result.getImportedCount() + " danh mục" : "File có lỗi, chưa nhập danh mục nào")
                .result(result)
                .build();
        return ResponseEntity.status(valid ? HttpStatus.OK : HttpStatus.BAD_REQUEST).body(response);
    }

    /** Lấy mọi category, kể cả đang ẩn hoặc đã xóa mềm, cho màn hình quản trị. */
    @GetMapping("/manage")
    public List<CategoryResponseDTO> getAllCategories() {
        return categoryService.getAllCategories();
    }

    /**
     * Lấy category chưa bị xóa mềm, gồm cả ACTIVE và INACTIVE, để CHECKER xem khi
     * duyệt event.
     */
    @GetMapping("/review")
    public List<CategoryResponseDTO> getCategoriesForReview() {
        return categoryService.getReviewCategories();
    }

    /** Lấy chi tiết category đang ACTIVE và chưa bị xóa mềm. */
    @GetMapping("/{categoryId}")
    public CategoryResponseDTO getCategory(@PathVariable Long categoryId) {
        return categoryService.getCategory(categoryId);
    }

    /** Tạo category mới ở trạng thái ACTIVE, nhận thông tin và file ảnh trong cùng multipart request. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CategoryResponseDTO> createCategory(
            @ModelAttribute @Valid CategoryRequestDTO request,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2000)
                .message("Tạo category thành công")
                .result(categoryService.createCategory(request, file))
                .build();
    }

    /** Cập nhật thông tin category chưa bị xóa mềm. */
    @PutMapping("/{categoryId}")
    public ApiResponse<CategoryResponseDTO> updateCategory(
            @PathVariable Long categoryId,
            @RequestBody @Valid CategoryRequestDTO request) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2001)
                .message("Cập nhật category thành công")
                .result(categoryService.updateCategory(categoryId, request))
                .build();
    }

    /**
     * Đổi trạng thái ACTIVE/INACTIVE để hiện hoặc ẩn category mà không xóa dữ liệu.
     */
    @PatchMapping("/{categoryId}/status")
    public ApiResponse<CategoryResponseDTO> updateCategoryStatus(
            @PathVariable Long categoryId,
            @RequestBody @Valid CategoryStatusRequestDTO request) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2004)
                .message("Đã cập nhật trạng thái category")
                .result(categoryService.updateCategoryStatus(categoryId, request.getStatus()))
                .build();
    }

    /** Khôi phục category đã xóa mềm. */
    @PatchMapping("/{categoryId}/restore")
    public ApiResponse<CategoryResponseDTO> restoreCategory(@PathVariable Long categoryId) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2005)
                .message("Đã khôi phục category")
                .result(categoryService.restoreCategory(categoryId))
                .build();
    }

    /** Thay ảnh category hiện có bằng file mới. */
    @PutMapping(value = "/{categoryId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CategoryResponseDTO> updateCategoryImage(
            @PathVariable Long categoryId,
            @RequestPart("file") MultipartFile file) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2003)
                .message("Đã cập nhật ảnh category")
                .result(categoryService.updateImage(categoryId, file))
                .build();
    }

    /** Xóa mềm category: lưu thời điểm xóa để có thể khôi phục về sau. */
    @DeleteMapping("/{categoryId}")
    public ApiResponse<CategoryResponseDTO> softDeleteCategory(@PathVariable Long categoryId) {
        return ApiResponse.<CategoryResponseDTO>builder()
                .code(2002)
                .message("Đã xóa category")
                .result(categoryService.softDeleteCategory(categoryId))
                .build();
    }
}
