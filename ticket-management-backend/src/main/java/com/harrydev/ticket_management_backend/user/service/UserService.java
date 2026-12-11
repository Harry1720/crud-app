package com.harrydev.ticket_management_backend.user.service;

import com.harrydev.ticket_management_backend.user.dto.request.*;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.harrydev.ticket_management_backend.user.dto.response.UserResponse;
import com.harrydev.ticket_management_backend.user.entity.User;
import com.harrydev.ticket_management_backend.user.entity.UserStatus;
import com.harrydev.ticket_management_backend.common.exception.AppException;
import com.harrydev.ticket_management_backend.common.exception.ErrorCode;
import com.harrydev.ticket_management_backend.user.mapper.UserMapper;
import com.harrydev.ticket_management_backend.user.repository.UserRepository;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.NotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.CreatedResponseUtil;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class UserService {
    private static final Set<String> MANAGED_REALM_ROLES = Set.of("CUSTOMER", "MAKER", "CHECKER");
    UserRepository userRepository;

    UserMapper userMapper;

    @NonFinal
    @Value("${keycloak.realm}")
    String realm;

    Keycloak keycloak; // Đây là đối tượng Admin Client dùng để giao tiếp với Keycloak.

    Cloudinary cloudinary;

    // ========= TẠO TÀI KHOẢN CỦA KHÁCH HÀNG ===========
    @Transactional
    public UserResponse createUser(CreateUserRequestDTO request) {
        // Public signup never accepts a role from the request.
        return createUserWithRealmRole(request, "CUSTOMER");
    }

    @Transactional
    public UserResponse syncCurrentUser(Jwt jwt) {
        String keycloakId = jwt.getSubject();
        ensureDefaultCustomerRole(keycloakId);
        return userRepository.findByKeycloakId(keycloakId)
                .map(userMapper::toUserResponse)
                .orElseGet(() -> createFederatedUser(jwt, keycloakId));
    }

    private void ensureDefaultCustomerRole(String keycloakId) {
        var keycloakUser = keycloak.realm(realm).users().get(keycloakId);
        boolean hasBusinessRole = keycloakUser.roles().realmLevel().listAll().stream()
                .anyMatch(role -> Set.of("ADMIN", "MAKER", "CHECKER", "CUSTOMER").contains(role.getName()));
        if (hasBusinessRole) return;

        RoleRepresentation customerRole = keycloak.realm(realm).roles().get("CUSTOMER").toRepresentation();
        keycloakUser.roles().realmLevel().add(Collections.singletonList(customerRole));
    }

    @Transactional
    public UserResponse getCurrentUser(Jwt jwt) {
        return userMapper.toUserResponse(findOrCreateCurrentUser(jwt));
    }

    @Transactional
    public UserResponse updateCurrentUser(Jwt jwt, UpdateCurrentUserProfileRequestDTO request) {
        User user = findOrCreateCurrentUser(jwt);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setDateOfBirth(request.getDateOfBirth());
        user.setGender(request.getGender());
        return userMapper.toUserResponse(userRepository.save(user));
    }

    private User findOrCreateCurrentUser(Jwt jwt) {
        return userRepository.findByKeycloakId(jwt.getSubject()).orElseGet(() -> {
            syncCurrentUser(jwt);
            return userRepository.findByKeycloakId(jwt.getSubject())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        });
    }

    private UserResponse createFederatedUser(Jwt jwt, String keycloakId) {
        String email = jwt.getClaimAsString("email");

        if (email == null || email.isBlank() || email.indexOf('@') <= 0) {
            throw new AppException(ErrorCode.OIDC_EMAIL_REQUIRED);
        }
        if (userRepository.existsByEmail(email)) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        String preferredUsername = jwt.getClaimAsString("preferred_username");
        String username = preferredUsername == null || preferredUsername.isBlank()
                ? email.substring(0, email.indexOf('@'))
                : preferredUsername;
        username = truncate(username, 50);
        if (userRepository.existsByUsername(username)) {
            String suffix = keycloakId.replaceAll("[^A-Za-z0-9]", "");
            suffix = suffix.substring(Math.max(0, suffix.length() - 8));
            username = truncate(username, 41) + "-" + suffix;
            if (userRepository.existsByUsername(username)) {
                throw new AppException(ErrorCode.DUPLICATE_DATA);
            }
        }

        String givenName = jwt.getClaimAsString("given_name");
        String familyName = jwt.getClaimAsString("family_name");
        String fullName = jwt.getClaimAsString("name");
        if ((givenName == null || givenName.isBlank()) && fullName != null && !fullName.isBlank()) {
            String[] nameParts = fullName.trim().split("\\s+", 2);
            givenName = nameParts[0];
            if ((familyName == null || familyName.isBlank()) && nameParts.length > 1) {
                familyName = nameParts[1];
            }
        }

        User user = new User();
        user.setKeycloakId(keycloakId);
        user.setUsername(username);
        user.setFirstName(truncate(nonBlank(givenName, username), 50));
        user.setLastName(truncate(nonBlank(familyName, "User"), 50));
        user.setEmail(email);
        user.setStatus(UserStatus.ACTIVE);
        return userMapper.toUserResponse(userRepository.save(user));
    }

    private String nonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    // ========== TẠO TÀI KHOẢN MAKER, CHECKER BỞI ROLE ADMIN ============
    @Transactional
    public UserResponse createStaffUser(CreateStaffUserRequestDTO request) {
        // StaffRole is restricted to MAKER and CHECKER; ADMIN cannot be supplied here.
        return createUserWithRealmRole(request, request.getRole().name());
    }

    private UserResponse createUserWithRealmRole(CreateUserRequestDTO request, String roleName) {
        // roleName: tên role sẽ gán trong Keycloak.
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new AppException(ErrorCode.USERNAME_EXISTED);
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        // 1. Tạo thông tin User cho Keycloak
        CredentialRepresentation credential = new CredentialRepresentation(); // Tạo đối tượng cấu hình mật khẩu cho
                                                                              // Keycloak.
        // CredentialRepresentation là một lớp trong Keycloak API dùng để đại diện cho
        // thông tin xác thực (credential) của người dùng hoặc client.

        credential.setType(CredentialRepresentation.PASSWORD); // loại thông tin xác thực là mật khẩu.
        credential.setValue(request.getPassword());
        credential.setTemporary(false); // Thiết lập mật khẩu không phải dạng tạm thời, nên user không bị ép đổi mật
                                        // khẩu ở lần đăng nhập đầu.

        UserRepresentation keycloakUser = new UserRepresentation();
        // UserRepresentation là một mô hình dữ liệu (data model / DTO) dùng để biểu
        // diễn thông tin và cấu trúc tài khoản người dùng
        // keycloakUser: Thông tin tài khoản gửi sang Keycloak để tạo tài khoản.

        keycloakUser.setUsername(request.getUsername());
        keycloakUser.setFirstName(request.getFirstName());
        keycloakUser.setLastName(request.getLastName());
        keycloakUser.setEmail(request.getEmail());
        keycloakUser.setEnabled(true);
        keycloakUser.setCredentials(Collections.singletonList(credential));
        // Collections.singletonList(credential): tạo danh sách chỉ có một phần tử.
        // Vì Hàm setCredentials của Keycloak yêu cầu tham số truyền vào phải là một
        // Danh sách (List) các thông tin xác thực. Điều này thiết kế như vậy vì một tài
        // khoản Keycloak có thể sở hữu nhiều phương thức xác thực cùng lúc (ví dụ: mật
        // khẩu, mã OTP, WebAuthn...).
        // Vì ở đây chúng ta chỉ muốn thiết lập một phương thức duy nhất là mật khẩu,
        // nên việc dùng Collections.singletonList() của Java là cách ngắn gọn và tối ưu
        // nhất. Nó tạo ra một danh sách chỉ chứa đúng 1 phần tử (đối tượng credential),
        // danh sách này là dạng chỉ đọc (immutable) và tiết kiệm bộ nhớ hơn so với việc
        // khởi tạo new ArrayList<>()

        var users = keycloak.realm(realm).users();
        // users là đối tượng đại diện cho API quản lý người dùng trong realm đã chọn.
        // realm(realm): chọn realm;
        // users(): truy cập chức năng quản lý người dùng.
        // var, cho phép Java suy luận kiểu biến từ biểu thức bên phải.

        String keycloakId = null;

        try {
            try (Response response = users.create(keycloakUser)) {
                // create(...): gửi yêu cầu tạo tài khoản đến Keycloak. Kết quả trả về là một
                // HTTP response.

                if (response.getStatus() == 409) {
                    throw new AppException(ErrorCode.DUPLICATE_DATA);
                }
                if (response.getStatus() != 201) {
                    throw new RuntimeException(
                            "Lỗi tạo user trên Keycloak: " + response.getStatusInfo().getReasonPhrase());
                }
                /*
                 * getStatusInfo(): lấy thông tin trạng thái HTTP.
                 * getReasonPhrase(): lấy mô tả ngắn của trạng thái.
                 */

                keycloakId = CreatedResponseUtil.getCreatedId(response);
                /*
                 * Khi bạn gọi API tạo mới một User hoặc Group trong Keycloak, Keycloak sẽ không
                 * trả về thông tin User kèm ID ngay lập tức. Thay vào đó, nó trả về một phản
                 * hồi HTTP có chứa một đường dẫn (URI) dẫn đến User đó trong Header Location
                 * (Ví dụ: .../users/d3b07384-d113-4c12-a169-d7589d6e5d02).
                 * CreatedResponseUtil sinh ra để giúp bạn bóc tách tự động và lấy ra chuỗi ID
                 * (d3b07384-d113-4c12-a169-d7589d6e5d02) ở cuối đường dẫn đó chỉ với một dòng
                 * code.
                 */
            }

            // =============== LẤY REALM ROLE =================
            RoleRepresentation realmRole = keycloak.realm(realm) // Chọn realm đang làm việc.
                    .roles() // Truy cập API quản lý realm roles.
                    .get(roleName) // Tìm role theo tên, ví dụ CUSTOMER, MAKER, CHECKER.
                    .toRepresentation(); // Lấy thông tin role dưới dạng RoleRepresentation.

            // RoleRepresentation là một mô hình dữ liệu (Java Class / JSON Object) dùng để
            // biểu diễn thông tin và cấu trúc của một Vai trò (Role).

            // =============== GÁN ROLE CHO USER TRONG KEYCLOAK ==================
            users.get(keycloakId)
                    .roles()
                    .realmLevel()
                    .add(Collections.singletonList(realmRole));

            /*
             * users.get(keycloakId): lấy tài khoản vừa tạo.
             * .roles(): truy cập các role của tài khoản.
             * .realmLevel(): chọn nhóm realm roles, khác với client roles.
             * .add(...): yêu cầu Keycloak gán role cho tài khoản.
             * Collections.singletonList(realmRole): truyền danh sách gồm một role.
             */

            // =========== LƯU THÔNG TIN USER MỚI VÀO DB ================
            User user = userMapper.toUser(request);
            user.setKeycloakId(keycloakId);
            user.setStatus(UserStatus.ACTIVE);
            return userMapper.toUserResponse(userRepository.save(user));
            /*
             * 1. save(user) lưu entity và trả về User.
             * 2. toUserResponse(...) chuyển User đó thành UserResponse.
             * 3. return trả UserResponse cho phía gọi.
             */

        } catch (RuntimeException exception) {
            // Avoid leaving an account in Keycloak without its role or local profile.

            if (keycloakId != null) {
                try {
                    users.get(keycloakId).remove();
                    /*
                     * users.get(keycloakId): lấy đối tượng quản lý tài khoản theo ID.
                     * remove(): gửi yêu cầu xóa tài khoản khỏi Keycloak.
                     */

                } catch (RuntimeException cleanupException) {
                    log.error("Không thể dọn user {} khỏi Keycloak sau khi tạo thất bại", keycloakId,
                            cleanupException);
                }

                // Cú pháp {} là placeholder của logger SLF4J. Giá trị keycloakId được đưa vào
                // vị trí đó.
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsers() {
        return userRepository.findAll().stream().map(user -> {
            UserResponse response = userMapper.toUserResponse(user);
            response.setId(user.getId());
            try {
                response.setRole(getManagedRole(user));
            } catch (AppException exception) {
                if (exception.getErrorCode() != ErrorCode.KEYCLOAK_USER_NOT_FOUND) throw exception;
                // A stale/mismatched Keycloak link should not prevent other users from loading.
                response.setRole("UNKNOWN");
            }
            return response;
        }).toList();
    }

    private String getManagedRole(User user) {
        List<RoleRepresentation> roles = getDirectRealmRoles(user);
        // Prefer staff roles in the display when CUSTOMER is also inherited from
        // Keycloak's default-roles composite. Configure that composite separately
        // if staff must not have CUSTOMER as an effective role.
        List<String> roleNames = roles.stream().map(RoleRepresentation::getName).toList();
        if (roleNames.contains("ADMIN")) return "ADMIN";
        if (roleNames.contains("MAKER")) return "MAKER";
        if (roleNames.contains("CHECKER")) return "CHECKER";
        return "CUSTOMER";
    }

    private List<RoleRepresentation> getDirectRealmRoles(User user) {
        try {
            return keycloak.realm(realm).users().get(user.getKeycloakId())
                    .roles().realmLevel().listAll();
        } catch (NotFoundException exception) {
            log.warn("Không tìm thấy hoặc không được phép đọc user Keycloak: appUserId={}, keycloakId={}, realm={}",
                    user.getId(), user.getKeycloakId(), realm);
            throw new AppException(ErrorCode.KEYCLOAK_USER_NOT_FOUND);
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(UUID id) {
        return userMapper.toUserResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequestDTO request) {

        User user = findUser(userId);
        // Cách 1
        // user.setPassword(request.getPassword());
        // user.setFirstName(request.getFirstName());
        // user.setLastName(request.getLastName());
        // user.setEmail(request.getEmail());
        // user.setPhoneNumber(request.getPhoneNumber());
        // user.setDateOfBirth(request.getDateOfBirth());
        // user.setGender(request.getGender());

        // Cách 2
        userMapper.updateUser(user, request);

        return userMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public String updateUserRole(UUID userId, UpdateUserRoleRequestDTO request) {
        User user = findUser(userId);
        var realm = keycloak.realm(this.realm);
        var keycloakUser = realm.users().get(user.getKeycloakId());
        List<RoleRepresentation> directRealmRoles = getDirectRealmRoles(user);
        var userRoleMapping = keycloakUser.roles().realmLevel();

        // Refuse to modify administrator accounts, even if their ADMIN role is not
        // assignable through the request enum.
        if (directRealmRoles.stream().anyMatch(role -> "ADMIN".equals(role.getName()))) {
            throw new AppException(ErrorCode.ROLE_CHANGE_NOT_ALLOWED);
        }

        AssignableUserRole requestedRole = request.getRole();
        String roleName = requestedRole.name();
        RoleRepresentation targetRole = realm.roles().get(roleName).toRepresentation();

        // Add the requested role first, then remove only obsolete business roles.
        // System mappings (including default-roles-*) and unrelated roles are retained.
        if (directRealmRoles.stream().noneMatch(role -> roleName.equals(role.getName()))) {
            userRoleMapping.add(List.of(targetRole));
        }

        List<RoleRepresentation> obsoleteRoles = directRealmRoles.stream()
                .filter(role -> MANAGED_REALM_ROLES.contains(role.getName()))
                .filter(role -> !roleName.equals(role.getName()))
                .toList();
        if (!obsoleteRoles.isEmpty()) {
            userRoleMapping.remove(obsoleteRoles);
        }
        return roleName;
    }

    @Transactional
    public UserResponse softDeleteUser(UUID id) {
        // userRepository.deleteById(id);

        User user = findUser(id);
        user.setDeleteAt(OffsetDateTime.now());
        return userMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse uploadAvatar(UUID id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EMPTY_IMAGE);
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new AppException(ErrorCode.OVER_SIZE_IMAGE);
        }

        String imageType = file.getContentType();
        // Lấy MIME type mà request cung cấp, ví dụ: image/jpeg, image/png, image/webp

        if (imageType == null || !imageType.startsWith("image/")) {
            throw new AppException(ErrorCode.NON_IMAGE);
        }

        User user = findUser(id);

        String oldAvatarPublicId = user.getAvatarPublicId();

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    /*
                     * cloudinary.uploader(): Lấy đối tượng phụ trách thao tác upload.
                     * .upload(...): Gửi nội dung file và các tùy chọn upload đến Cloudinary.
                     * 
                     * Hàm nhận hai đối số chính:
                     * 1. file.getBytes(): dữ liệu file.
                     * 2. ObjectUtils.asMap(...): các tùy chọn upload.
                     */

                    file.getBytes(), // Đọc nội dung file thành mảng byte
                                     // (byte[]) để SDK upload dữ liệu ảnh.
                    ObjectUtils.asMap( // Tạo Map chứa những tùy chọn upload.
                            "folder", "event_management/avatars", // Lưu ảnh trong thư mục được chỉ định trên
                                                                  // Cloudinary.
                            "public_id", "avatar-" + id + "-" + UUID.randomUUID(), // Đặt định danh cho tài nguyên ảnh.
                            "resource_type", "image" // Xác định loại tài nguyên upload là ảnh.
                    ));

            /*
             * Cloudinary SDK trả về thông tin upload dưới dạng một cấu trúc kiểu Map.
             * Map<K, V> là cấu trúc lưu dữ liệu theo cặp khóa – giá trị.
             * - ? thứ nhất: kiểu khóa chưa xác định cụ thể.
             * - ? thứ hai: kiểu giá trị chưa xác định cụ thể.
             */

            user.setAvatarUrl((String) result.get("secure_url"));
            // Lấy giá trị tương ứng với khóa secure_url trong Map, tức URL HTTPS của ảnh =>
            // Ép kiểu giá trị sang String, vì Map<?, ?> không cho phép Java suy ra sẵn kiểu
            // cụ thể của giá trị lấy ra.
            user.setAvatarPublicId((String) result.get("public_id"));

            try {
                user = userRepository.saveAndFlush(user);
            } catch (RuntimeException exception) {
                deleteAvatarFromCloudinary(user.getAvatarPublicId());
                throw exception;
            }

            deleteAvatarIfTransactionRollsBack(user.getAvatarPublicId());

            if (oldAvatarPublicId != null && !oldAvatarPublicId.equals(user.getAvatarPublicId())) {
                // Nếu user chưa có avatar cũ, oldAvatarPublicId sẽ là null. Điều kiện kiểm tra
                // sẽ bỏ qua bước xóa ảnh cũ; avatar mới vẫn được upload và lưu bình thường.
                deleteOldAvatarAfterTransactionCommits(oldAvatarPublicId);
            }

            return userMapper.toUserResponse(user);
        } catch (IOException e) {
            throw new RuntimeException("Không đọc được file ảnh", e);
        }
    }

    @Transactional
    public UserResponse uploadCurrentUserAvatar(Jwt jwt, MultipartFile file) {
        User user = findOrCreateCurrentUser(jwt);
        return uploadAvatar(user.getId(), file);
    }

    private void deleteAvatarFromCloudinary(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            if (!"ok".equals(result.get("result"))) {
                log.warn("Cloudinary không xóa được avatar với public ID {}: {}", publicId, result);
            }
        } catch (IOException | RuntimeException exception) {
            log.warn("Không thể xóa avatar trên Cloudinary với public ID {}", publicId, exception);
        }
    }

    private void deleteAvatarIfTransactionRollsBack(String publicId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    deleteAvatarFromCloudinary(publicId);
                }
            }
        });
    }

    private void deleteOldAvatarAfterTransactionCommits(String publicId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteAvatarFromCloudinary(publicId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteAvatarFromCloudinary(publicId);
            }
        });
    }

    @Transactional
    public UserResponse updateUserStatus(UUID userId, UserStatus status) {
        User user = findUser(userId);
        try {
            List<RoleRepresentation> directRoles = getDirectRealmRoles(user);
            if (directRoles.stream().anyMatch(role -> "ADMIN".equals(role.getName()))) {
                throw new AppException(ErrorCode.ROLE_CHANGE_NOT_ALLOWED);
            }
            var userResource = keycloak.realm(realm).users().get(user.getKeycloakId());
            UserRepresentation representation = userResource.toRepresentation();
            representation.setEnabled(status == UserStatus.ACTIVE);
            userResource.update(representation);
        } catch (AppException exception) {
            if (exception.getErrorCode() == ErrorCode.ROLE_CHANGE_NOT_ALLOWED) {
                throw exception;
            }
            log.warn("Không đồng bộ được trạng thái enabled trên Keycloak cho userId={}", userId, exception);
        } catch (RuntimeException exception) {
            log.warn("Không đồng bộ được trạng thái enabled trên Keycloak cho userId={}", userId, exception);
        }
        user.setStatus(status);
        return userMapper.toUserResponse(userRepository.save(user));
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }
}
