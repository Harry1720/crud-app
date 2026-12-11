package com.harrydev.ticket_management_backend.category.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.harrydev.ticket_management_backend.category.dto.request.CategoryRequestDTO;
import com.harrydev.ticket_management_backend.category.dto.response.CategoryResponseDTO;
import com.harrydev.ticket_management_backend.category.dto.response.CategoryImportResultDTO;
import com.harrydev.ticket_management_backend.category.entity.Category;
import com.harrydev.ticket_management_backend.category.entity.CategoryStatus;
import com.harrydev.ticket_management_backend.category.mapper.CategoryMapper;
import com.harrydev.ticket_management_backend.category.repository.CategoryRepository;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class CategoryService {

    CategoryRepository categoryRepository;
    CategoryMapper categoryMapper;
    Cloudinary cloudinary;

    private record ImportedCategory(String name, String description, int rowNumber) {}

    /** Validate the entire workbook before inserting any category. Columns: name, description. */
    @Transactional
    public CategoryImportResultDTO importCategories(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return importFailure(List.of("File Excel đang trống."));
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return importFailure(List.of("File không được lớn hơn 5 MB."));
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            return importFailure(List.of("Chỉ chấp nhận file .xlsx."));
        }

        List<String> errors = new ArrayList<>();
        List<ImportedCategory> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter(Locale.ROOT);
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            if (workbook.getNumberOfSheets() == 0) {
                return importFailure(List.of("Workbook không có sheet nào."));
            }
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(0);
            int nameColumn = findColumn(header, formatter, "name", "tên", "ten");
            int descriptionColumn = findColumn(header, formatter, "description", "mô tả", "mo ta");
            if (nameColumn < 0) {
                return importFailure(List.of("Dòng đầu phải có cột name (hoặc tên)."));
            }

            Set<String> namesInFile = new HashSet<>();
            for (int index = 1; index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null) continue;
                String name = cellText(row.getCell(nameColumn), formatter).trim();
                String description = descriptionColumn >= 0
                        ? cellText(row.getCell(descriptionColumn), formatter).trim()
                        : "";
                if (name.isEmpty() && description.isEmpty()) continue;
                int rowNumber = index + 1;
                if (name.isEmpty()) {
                    errors.add("Dòng " + rowNumber + ": thiếu tên danh mục.");
                    continue;
                }
                if (name.length() > 100) {
                    errors.add("Dòng " + rowNumber + ": tên danh mục vượt quá 100 ký tự.");
                    continue;
                }
                String normalized = name.toLowerCase(Locale.ROOT);
                if (!namesInFile.add(normalized)) {
                    errors.add("Dòng " + rowNumber + ": tên danh mục bị trùng trong file.");
                    continue;
                }
                if (categoryRepository.existsByNameIgnoreCase(name)) {
                    errors.add("Dòng " + rowNumber + ": danh mục '" + name + "' đã tồn tại.");
                    continue;
                }
                rows.add(new ImportedCategory(name, description, rowNumber));
            }
        } catch (Exception exception) {
            return importFailure(List.of("Không đọc được workbook .xlsx hợp lệ."));
        }

        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add("File không có dòng danh mục nào để nhập.");
        }
        if (!errors.isEmpty()) return importFailure(errors);

        List<Category> categories = rows.stream().map(row -> {
            Category category = new Category();
            category.setName(row.name());
            category.setDescription(row.description());
            category.setStatus(CategoryStatus.ACTIVE);
            return category;
        }).toList();
        categoryRepository.saveAll(categories);
        return CategoryImportResultDTO.builder().importedCount(categories.size()).errors(List.of()).build();
    }

    private int findColumn(Row header, DataFormatter formatter, String... acceptedNames) {
        if (header == null) return -1;
        for (Cell cell : header) {
            String value = formatter.formatCellValue(cell).trim().toLowerCase(Locale.ROOT);
            for (String accepted : acceptedNames) {
                if (accepted.equals(value)) return cell.getColumnIndex();
            }
        }
        return -1;
    }

    private String cellText(Cell cell, DataFormatter formatter) {
        return cell == null ? "" : formatter.formatCellValue(cell);
    }

    private CategoryImportResultDTO importFailure(List<String> errors) {
        return CategoryImportResultDTO.builder().importedCount(0).errors(errors).build();
    }

    /**
     * Trả về category đang hoạt động và chưa bị xóa mềm cho các luồng xem/chọn/lọc
     * event.
     */
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getActiveCategories() {
        List<Category> categories = categoryRepository
                .findAllByStatusAndDeletedAtIsNullOrderByNameAsc(CategoryStatus.ACTIVE);
        /*
         * Cách ánh xạ danh sách trực tiếp trong service:
         * return categories.stream().map(categoryMapper::toResponse).toList();
         *
         * stream() duyệt qua từng Category, map() gọi mapper để chuyển từng phần tử
         * thành CategoryResponseDTO, còn toList() gom các DTO thành một danh sách.
         * Cách hiện tại giao việc ánh xạ cả danh sách cho MapStruct; MapStruct dùng
         * phương thức toResponse(Category) ở trên để chuyển đổi từng phần tử.
         */

        /*
         * - * .stream() — tạo một luồng xử lý các phần tử của danh sách.
         * - - stream() không tự thay đổi danh sách ban đầu và cũng chưa tự tạo danh
         * sách kết quả cuối cùng.
         * - - Nó chuẩn bị luồng xử lý cho các thao tác tiếp theo, cho phép áp dụng liên
         * tiếp các phép toán xử lý tiếp theo mà không làm biến đổi bộ nhớ của danh sách
         * gốc.
         * -
         * - * .map() — biến đổi từng phần tử trong Stream - lấy từng phần tử, thực hiện
         * hàm trong đó, rồi chuyển kết quả sang luồng mới..
         * -
         * - * categoryMapper::toResponse tương đương .map(category ->
         * categoryMapper.toResponse(category)), đọc là: “Với mỗi phần tử, gọi mapper để
         * chuyển Category thành CategoryResponseDTO.”
         * - - :: là toán tử tham chiếu method.
         * - - Chuyển đổi: Category => CategoryResponseDTO
         * -
         * - * .toList() — thu thập kết quả thành danh sách List<CategoryResponseDTO>
         */
        return categoryMapper.toResponseList(categories);
    }

    /**
     * Trả về category chưa bị xóa mềm, bao gồm cả loại đang ẩn, để CHECKER tham
     * khảo khi duyệt event.
     */
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getReviewCategories() {
        List<Category> categories = categoryRepository.findAllByDeletedAtIsNullOrderByNameAsc();
        return categoryMapper.toResponseList(categories);
    }

    /** Trả về toàn bộ category, kể cả đã xóa mềm, để ADMIN quản lý và khôi phục. */
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getAllCategories() {
        List<Category> categories = categoryRepository.findAllByOrderByNameAsc();
        return categoryMapper.toResponseList(categories);
    }

    /** Tìm chi tiết category chỉ khi category đang ACTIVE và chưa bị xóa mềm. */
    @Transactional(readOnly = true)
    public CategoryResponseDTO getCategory(Long id) {
        return categoryMapper.toResponse(categoryRepository
                .findByIdAndStatusAndDeletedAtIsNull(id, CategoryStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND)));
    }

    /**
     * Tạo category ở trạng thái ACTIVE; chuẩn hóa khoảng trắng tên và kiểm tra
     * trùng tên.
     */
    @Transactional
    public CategoryResponseDTO createCategory(CategoryRequestDTO request, MultipartFile file) {
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new AppException(ErrorCode.CATEGORY_NAME_EXISTED);
        }

        Category category = new Category();
        categoryMapper.applyRequestToCategory(request, category);
        category.setName(name);
        category.setStatus(CategoryStatus.ACTIVE);

        // ==========================================
        category = categoryRepository.save(category);
        // Lưu danh mục và lấy ID để truyền vào hàm lưu ảnh lên cloudinary.

        if (file != null) {
            UploadedImage uploadedImage = uploadImageToCloudinary(file, category.getId());
            category.setBannerImageUrl(uploadedImage.url());
            category.setBannerImagePublicId(uploadedImage.publicId());

            // ================================================
            try {
                category = categoryRepository.saveAndFlush(category);
            } catch (RuntimeException exception) {
                deleteImageFromCloudinary(uploadedImage.publicId());
                // nếu database không lưu được, xóa ảnh vừa tải lên. Nếu không xóa, ảnh đó sẽ
                // nằm trên Cloudinary nhưng không có category nào tham chiếu tới nó.
                throw exception;
            }
            deleteImageIfTransactionRollsBack(uploadedImage.publicId());
            // đăng ký việc dọn ảnh nếu transaction sau đó bị rollback. Việc này xử lý
            // trường hợp save() chưa báo lỗi nhưng transaction thất bại khi commit.
        }

        return categoryMapper.toResponse(category);
    }

    /** Cập nhật category còn hiệu lực, từ chối tên trùng với category khác. */
    @Transactional
    public CategoryResponseDTO updateCategory(Long id, CategoryRequestDTO request) {
        Category category = findCategory(id);
        ensureNotDeleted(category);
        String name = request.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new AppException(ErrorCode.CATEGORY_NAME_EXISTED);
        }
        categoryMapper.applyRequestToCategory(request, category);
        category.setName(name);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    /**
     * Đổi trạng thái ACTIVE/INACTIVE để ẩn hoặc hiện category mà không xóa bản ghi.
     */
    @Transactional
    public CategoryResponseDTO updateCategoryStatus(Long id, CategoryStatus status) {
        Category category = findCategory(id);
        ensureNotDeleted(category);
        category.setStatus(status);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    /**
     * Đánh dấu category đã xóa bằng deletedAt; bản ghi vẫn được lưu để có thể khôi
     * phục.
     */
    @Transactional
    public CategoryResponseDTO softDeleteCategory(Long id) {
        Category category = findCategory(id);
        ensureNotDeleted(category);
        category.setDeletedAt(OffsetDateTime.now());
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    /** Gỡ dấu xóa mềm để category xuất hiện lại trong danh sách quản trị. */
    @Transactional
    public CategoryResponseDTO restoreCategory(Long id) {
        Category category = categoryRepository.findByIdAndDeletedAtIsNotNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        category.setDeletedAt(null);
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    /**
     * Kiểm tra file ảnh, tải ảnh mới lên Cloudinary và cập nhật URL cùng public ID.
     */
    @Transactional
    public CategoryResponseDTO updateImage(Long id, MultipartFile file) {
        Category category = findCategory(id);
        ensureNotDeleted(category);
        String oldPublicId = category.getBannerImagePublicId();
        UploadedImage uploadedImage = uploadImageToCloudinary(file, id);

        category.setBannerImageUrl(uploadedImage.url());
        category.setBannerImagePublicId(uploadedImage.publicId());
        try {
            category = categoryRepository.saveAndFlush(category);
            // Nếu đổi sang save(category), JPA vẫn lưu thay đổi, nhưng thường chưa gửi SQL
            // xuống database ngay. Trong method có @Transactional, SQL thường được flush
            // khi transaction commit. Khi đó, lỗi constraint có thể phát sinh sau khi
            // method đã return, nên catch ngay quanh save() không bắt được lỗi ấy
        } catch (RuntimeException exception) {
            deleteImageFromCloudinary(uploadedImage.publicId());
            // nếu database không lưu được, xóa ảnh vừa tải lên. Nếu không xóa, ảnh đó sẽ
            // nằm trên Cloudinary nhưng không có category nào tham chiếu tới nó.

            throw exception;
        }

        deleteImageIfTransactionRollsBack(uploadedImage.publicId());
        // đăng ký việc dọn ảnh nếu transaction sau đó bị rollback. Việc này xử lý
        // trường hợp save() chưa báo lỗi nhưng transaction thất bại khi commit.

        if (oldPublicId != null && !oldPublicId.equals(uploadedImage.publicId())) {
            // Kiểm tra có ảnh cũ hay không & Kiểm tra Public ID cũ khác Public ID mới.
            deleteImageAfterTransactionCommits(oldPublicId);
        }
        return categoryMapper.toResponse(category);
    }

    private UploadedImage uploadImageToCloudinary(MultipartFile file, Long categoryId) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EMPTY_IMAGE);
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new AppException(ErrorCode.OVER_SIZE_IMAGE);
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new AppException(ErrorCode.NON_IMAGE);
        }

        try {
            Map<?, ?> uploadResult = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "event_management/categories",
                            "public_id", "category-" + categoryId + "-" + UUID.randomUUID(),
                            "resource_type", "image"));

            return new UploadedImage(
                    (String) uploadResult.get("secure_url"),
                    (String) uploadResult.get("public_id"));
        } catch (IOException exception) {
            throw new RuntimeException("Không đọc được file hình danh mục", exception);
        }
    }

    private void deleteImageFromCloudinary(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
            // Tại sao dùng return mà không phải throw? Vì không có Public ID thì không có
            // ảnh cụ thể để xóa. Đây được xem là trường hợp không cần thực hiện thao tác.
        }
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            // ObjectUtils.emptyMap(): Truyền một Map rỗng cho tham số tùy chọn (options),
            // báo cho Cloudinary biết ta không cần cấu hình thêm điều kiện đặc biệt nào
            // (như invalidate CDN cache...).

            // Map<?, ?> result = ...: Cloudinary sẽ trả về một file JSON dạng Map, chứa các
            // thông tin về kết quả của lệnh xóa

            if (!"ok".equals(result.get("result"))) {

                // Lấy giá trị của key "result" trong Map vừa nhận được. Nếu việc xóa thành
                // công, Cloudinary sẽ trả về "result": "ok".

                log.warn("Cloudinary không xóa được ảnh category với public ID {}: {}", publicId, result);
            }
        } catch (IOException | RuntimeException exception) {
            log.warn("Không thể xóa ảnh category cũ trên Cloudinary với public ID {}", publicId, exception);
        }
    }

    /** Chỉ xóa ảnh mới trên Cloudinary nếu giao dịch lưu category bị rollback. */
    private void deleteImageIfTransactionRollsBack(String publicId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        // * TransactionSynchronizationManager là tiện ích của Spring để đăng ký việc
        // cần làm sau khi transaction database kết thúc.
        // * TransactionSynchronizationManager.isSynchronizationActive(): Kiểm tra xem
        // đoạn code này có đang được chạy bên trong một ngữ cảnh giao dịch của Spring
        // (thường là một hàm được gắn @Transactional) hay không.
        // = Tưởng tượng như một người trung gian thông báo trạng thái giao dịch của DB
        // cho Cloudinary.

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            // Đăng ký một bộ lắng nghe (Callback) vào Transaction
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    // kiểm tra xem Transaction vừa bị hỏng và Rollback dữ liệu DB không.
                    deleteImageFromCloudinary(publicId);
                }
            }
        });
        // "Synchronization" = việc xóa ảnh trên Cloudinary phải đồng bộ (ăn theo) trạng
        // thái của Database. Chỉ khi nào Database phát tín hiệu 'Bị vỡ và quay lui
        // (Rollback)' thì mới được kích hoạt lệnh xóa ảnh.
    }

    /**
     * Chỉ xóa ảnh cũ sau khi URL ảnh mới đã được commit vào database.
     * Dùng cho UpdateImage
     */
    private void deleteImageAfterTransactionCommits(String publicId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteImageFromCloudinary(publicId);
            return;
        }
        /*
         * Trong Spring Boot, @Transactional hoạt động dựa trên cơ chế Proxy.
         * Nếu một hàm không có @Transactional gọi một hàm có @Transactional nằm trong
         * cùng một Class, thì tính năng Transaction sẽ bị vô hiệu hóa hoàn toàn (Spring
         * Proxy không bắt được lời gọi hàm nội bộ).
         * 
         * Nếu vô tình lỗi này xảy ra, Transaction sẽ không tồn tại.
         * Lúc này, khối if đóng vai trò là "phao cứu sinh". Ít nhất nó vẫn giúp xóa
         * được bức ảnh cũ trên Cloudinary (dù là xóa ngay lập tức chứ không chờ Commit
         * được nữa), thay vì văng lỗi sập cả tiến trình.
         */
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteImageFromCloudinary(publicId);
            }
        });
    }

    private record UploadedImage(String url, String publicId) {
    }

    /** Tìm category theo ID, báo CATEGORY_NOT_FOUND nếu không tồn tại. */
    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    /** Ngăn chỉnh sửa hoặc xóa lặp lại category đã bị xóa mềm. */
    private void ensureNotDeleted(Category category) {
        if (category.getDeletedAt() != null) {
            throw new AppException(ErrorCode.CATEGORY_NOT_FOUND);
        }
    }

}
