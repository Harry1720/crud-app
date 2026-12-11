# Event Management & Booking System

Hướng dẫn cấu hình OIDC/Keycloak bằng tiếng Việt: [docs/cau-hinh-keycloak-oidc.mdx](docs/cau-hinh-keycloak-oidc.mdx).
Các biến môi trường local mẫu: [.env.example](.env.example). Spring Boot không tự nạp `.env`; hãy khai báo biến trong cấu hình chạy của IDE hoặc môi trường shell.

**Bản tóm tắt để triển khai (v2.1, rút gọn)**
_Cập nhật 16/10/2026. Role do Keycloak quản lý, không lưu trong DB._

> Mã nguồn hiện dùng các role `ADMIN`, `MAKER`, `CHECKER`, `CUSTOMER`. Các mục Jasper Import/Export, Message Queue/Cache và Design Pattern nằm ngoài phạm vi hoàn thiện lần này.

---

## 1. Hệ thống làm gì

Nền tảng bán vé sự kiện: Organizer tạo event, Checker duyệt (Maker-Checker bằng Camunda), Customer đặt vé, và có quy trình hoàn vé giữa Checker và Admin.

```
Organizer tạo Event → Submit → Checker duyệt → Publish → Customer đặt vé → Vé
```

## 2. Các quyết định đã chốt

| Vấn đề          | Quyết định                                                                                                                                    |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Role            | Quản lý hoàn toàn trong Keycloak (realm role ADMIN, MAKER, CHECKER, CUSTOMER), đọc từ JWT. DB không có bảng `roles` và không có cột role. |
| Tạo tài khoản   | CUSTOMER tự đăng ký. MAKER, CHECKER do ADMIN tạo (backend gọi Keycloak Admin API). ADMIN là tài khoản seed.                               |
| Bảng users      | Chỉ lưu profile: id, keycloak_id, email, full_name, phone, status. Không có password.                                                         |
| Bán vé          | Theo hạng vé (không seat map). Giữ chỗ bằng `quantity_held`, hết hạn sau 15 phút.                                                             |
| Thanh toán      | Mock, không cổng thật. Tiền VND, kiểu `NUMERIC(15,2)`.                                                                                        |
| Event           | Approve thì sang PUBLISHED luôn (không có trạng thái APPROVED riêng).                                                                         |
| Maker ≠ Checker | Người duyệt không được là người tạo event.                                                                                                    |
| Refund          | Quy trình BPMN thứ hai, mô phỏng. Bước 1 do CHECKER, bước 2 do ADMIN.                                                                         |
| Persistence     | JPA/Hibernate cho CRUD, MyBatis cho tìm kiếm, dashboard, báo cáo.                                                                             |
| Camunda         | Bản 7.x, embedded trong Spring Boot. Process bắt đầu khi Submit.                                                                              |

## 3. Vai trò

| Role      | Việc chính                                                                                                                         |
| --------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| ADMIN     | Quản lý user và category, xem mọi event, hủy event, duyệt hoàn vé bước 2, xem dashboard, report, import/export. Không duyệt event. |
| MAKER | Tạo/sửa event của mình, thiết lập hạng vé, upload ảnh và giấy phép, Submit, theo dõi trạng thái duyệt và vé bán.                   |
| CHECKER   | Xem hàng chờ, Approve hoặc Reject (bắt buộc ghi lý do khi Reject), duyệt hoàn vé bước 1.                                           |
| CUSTOMER  | Tìm và xem event, đặt vé, xem hoặc hủy booking, yêu cầu hoàn vé, nhận mã vé.                                                       |

## 4. Vòng đời trạng thái

```
EVENT   DRAFT ─Submit─► PENDING_APPROVAL ─Approve─► PUBLISHED ─hết giờ (job)─► COMPLETED
          ▲                    │ Reject                 └─Cancel─► CANCELLED
          └──── Edit ──── REJECTED ◄──────┘

BOOKING PENDING ─pay (mock)─► CONFIRMED ─sau event─► COMPLETED
           │ hủy / hết hạn        │ yêu cầu hoàn vé
           ▼                      ▼
       CANCELLED          REFUND_PENDING ─► REFUNDED  (bị từ chối: về CONFIRMED)

REFUND  PENDING_REVIEW (Checker) ─► PENDING_ACCOUNTING (Admin) ─► REFUNDED
               └──────────── từ chối ở bước nào cũng ─► REJECTED
```

- Event đang PENDING_APPROVAL thì khóa sửa (kể cả hạng vé). Chỉ DRAFT mới xóa được (xóa mềm).
- Tổng số vé các hạng không vượt `capacity` của event.
- Hủy event: booking PENDING bị hủy, booking CONFIRMED tự tạo yêu cầu hoàn vé.
- Hủy booking: PENDING hủy ngay; CONFIRMED phải đi qua refund.
- Sửa event đã PUBLISHED (giá, số lượng, thời gian): Core thì khóa; nếu còn thời gian thì cho sửa nhưng phải duyệt lại.

## 5. Luồng đặt vé và chống bán vượt

- Kiểm tra: event PUBLISHED, trong thời gian đăng ký, hạng vé đang mở bán, không vượt `max_per_booking`.
- Giữ chỗ nguyên tử: `UPDATE ticket_types SET quantity_held = quantity_held + :q WHERE id = :id AND quantity_total - quantity_sold - quantity_held >= :q`. Không cập nhật được dòng nào nghĩa là hết vé (HTTP 409).
- Tạo booking PENDING, `expires_at` = bây giờ + 15 phút. `booking_items` lưu `unit_price` tại thời điểm mua.
- Thanh toán mock trong hạn: held giảm, sold tăng, booking CONFIRMED, phát hành vé.
- Job chạy mỗi phút: booking PENDING quá hạn thì CANCELLED (EXPIRED) và trả lại `quantity_held`.

## 6. Dữ liệu (PostgreSQL)

_Khóa chính BIGINT tự tăng; thời gian TIMESTAMPTZ; mọi bảng chính có created_at, updated_at. Không có bảng roles._

| Bảng                | Cột chính                                                                                                                                                                               |
| ------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| users               | keycloak_id (unique), email (unique), full_name, phone, status (ACTIVE/INACTIVE)                                                                                                        |
| categories          | name (unique), description, icon_url, status                                                                                                                                            |
| events              | title, description, category_id, location, capacity, banner_image_url, start/end_datetime, registration_start/end, status, cancel_reason, organizer_id, process_instance_id, deleted_at |
| event_images        | event_id, image_url, sort_order                                                                                                                                                         |
| event_documents     | event_id, doc_type (PERMIT/OTHER), file_name, file_url, uploaded_by                                                                                                                     |
| event_approval_logs | event_id, action (SUBMIT/APPROVE/REJECT/CANCEL), action_by, from_status, to_status, comment (bắt buộc khi REJECT/CANCEL)                                                                |
| ticket_types        | event_id, name, price, quantity_total, quantity_sold, quantity_held, sale_start/end, max_per_booking, status, version                                                                   |
| bookings            | booking_code (unique), user_id, event_id, total_amount, status, cancel_reason, payment_method, paid_at, expires_at, version                                                             |
| booking_items       | booking_id, ticket_type_id, quantity, unit_price (giá lúc mua), subtotal                                                                                                                |
| tickets             | booking_item_id, ticket_code (unique), status (ISSUED/REFUNDED/CANCELLED)                                                                                                               |
| refund_requests     | booking_id, requested_by, reason, refund_amount, status, reviewed_by/at/comment, accounting_by/at/comment, rejection_reason, process_instance_id                                        |
| notifications       | user_id, type, title, content, ref_type, ref_id, is_read                                                                                                                                |

## 7. API chính (prefix `/api`)

_Login, register, forgot password do Keycloak xử lý, không có endpoint riêng. Lỗi trả thống nhất `{status, code, message, errors[]}`; 409 cho hết vé hoặc sai trạng thái._

| Nhóm     | Endpoint                                                                                                                                                                                            | Role                        |
| -------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------- |
| User     | `GET /users/me`; `GET, POST /users`; `PUT /users/{id}`; `PATCH /users/{id}/status`<br>(role lấy từ Keycloak Admin API theo trang)                                                                   | ADMIN (me: mọi role)        |
| Category | `GET /categories`, `/categories/{id}`; `POST, PUT, DELETE` (xóa mềm); `POST /categories/import`                                                                                                     | Đọc: public; ghi: ADMIN     |
| Event    | `GET /public/events`, `GET /public/events/search` (lọc, phân trang), `GET /public/events/{id}`; Maker: `GET, POST /events`, `GET, PUT, DELETE /events/{id}`, `PATCH /events/{id}/submit`, ảnh/tài liệu và approval logs | Public / MAKER |
| Duyệt    | `GET /checker/events`, `GET /checker/events/{id}`, `PATCH /checker/events/{id}/approve`, `/reject`                                                                                                  | CHECKER                     |
| Hạng vé  | `GET /ticket/{eventId}/ticket`; Maker CRUD `GET, POST /events/{eventId}/tickets`, `PUT, DELETE /events/{eventId}/tickets/{ticketId}`                                                               | Đọc: public; ghi: MAKER     |
| Booking  | `POST /bookings`; `GET /bookings/my-bookings`, `/bookings/{id}`, `/bookings/{id}/tickets`; `POST /bookings/{id}/pay`, `/cancel`                                                                     | CUSTOMER                    |
| Refund   | `POST /bookings/{id}/refund-request`; `GET /refunds/my`, `/refunds/pending`, `/refunds`; `POST /refunds/{id}/approve`, `/reject`                                                                    | CUSTOMER / CHECKER / ADMIN  |
| Khác     | `GET /notifications`, `PATCH /notifications/{id}/read`; `GET /dashboard/summary`, `/dashboard/revenue`; `GET /reports/events`, `/reports/bookings` và tải CSV                                     | Theo role                   |

## 8. Workflow Camunda

```
1) event_approval_process
   Start (Submit) → Service: set PENDING_APPROVAL + log + báo Checker
   → User Task: Review (nhóm CHECKER) → Gateway
       Approve → Service: PUBLISHED + log → Gửi mail Organizer → End
       Reject  → Service: REJECTED + log (lý do) → Gửi mail Organizer → End

2) refund_process
   Start → booking REFUND_PENDING → User Task: CS Review (CHECKER) → Gateway
       Từ chối → booking về CONFIRMED, báo khách → End
       Duyệt → User Task: Accounting (ADMIN) → Gateway (từ chối như trên)
       Duyệt → Service: Refund (mock): booking, tickets = REFUNDED → Báo khách → End
```

- Angular chỉ gọi REST của Spring Boot, không gọi Camunda trực tiếp. Spring start process khi Submit và complete task khi Approve/Reject (tìm task theo `businessKey` = eventId).
- Mọi thay đổi status và ghi log nằm trong Java Delegate để nhất quán với Camunda.
- Trang chi tiết event trong Admin hiển thị lịch sử và sơ đồ BPMN, tô sáng bước tương ứng với trạng thái hiện tại.

## 9. Phạm vi bàn giao

| Mức | Nội dung |
| --- | --- |
| Hoàn thiện trong repo | Keycloak auth, User, Category (import Excel bằng Apache POI), Event + hạng vé + upload, Maker-Checker Camunda, Booking (giữ chỗ, hết hạn, mock pay, phát hành vé), Notification, refund BPMN, Dashboard và báo cáo CSV |
| Cấu hình theo môi trường | PostgreSQL, Keycloak realm/client/roles/SMTP, Cloudinary, CORS, reverse proxy cho production |
| Could | Seat map, QR check-in, Custom User Provider cho Keycloak |
| Won't | Payment thật, hoàn tiền thực tế, AI recommendation, chat, real-time bidding |

## 10. Công nghệ và checklist theo Excel

| Yêu cầu Excel                              | Đáp ứng bằng                                                                                                                  |
| ------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------- |
| Angular, SCSS, Tailwind/Bootstrap, icon    | Angular + TypeScript, Tailwind 3.4 + SCSS, bootstrap-icons                                                                    |
| Spring Boot, JPA, Hibernate, MyBatis       | JPA cho CRUD, MyBatis cho query báo cáo/tìm kiếm; PostgreSQL + Flyway                                                         |
| Login/Logout/Register/Forgot Password, JWT | Keycloak (mật khẩu, register, reset do Keycloak; cần cấu hình SMTP)                                                           |
| Category import                            | Import `.xlsx` bằng Apache POI; kiểm tra toàn bộ file trước khi ghi dữ liệu                                                   |
| Camunda maker-checker                      | Maker gửi duyệt, Checker duyệt/từ chối, lưu lịch sử; refund có luồng Checker rồi Admin                                       |
| Báo cáo                                     | Dashboard và báo cáo sự kiện/booking qua API; tải CSV                                                                         |
| Không thuộc phạm vi phiên này               | Import/Export bằng Jasper; Message Queue/Cache; Design Pattern                                                               |

## 11. Chạy local

### Yêu cầu

- Java 21, PostgreSQL, Node.js và npm tương thích với phiên bản trong `frontend/package.json`.
- Keycloak chạy ở `http://localhost:8081`, realm `ticket_management_realm`.
- Cloudinary credentials nếu cần upload ảnh danh mục hoặc avatar.

### Cấu hình

1. Tạo PostgreSQL database `ticket_db` (mặc định cổng `5434`) và database `keycloak` theo cấu hình local của bạn.
2. Sao chép `.env.example` thành `.env`, điền thông tin database, Keycloak Admin API và Cloudinary. Spring Boot không tự nạp `.env`; nhập các biến trong cấu hình chạy IDE hoặc export chúng vào shell.
3. Tạo realm `ticket_management_realm` trong Keycloak, cấu hình public OIDC client cho Angular và confidential client `ticket-app` có quyền quản lý users/roles. Tạo realm roles `ADMIN`, `MAKER`, `CHECKER`, `CUSTOMER`.
4. Cấu hình issuer URI và redirect URI theo hướng dẫn [OIDC/Keycloak](docs/cau-hinh-keycloak-oidc.mdx). Tài khoản đầu tiên cần được gán role `ADMIN` thủ công trong Keycloak.

### Khởi chạy

```bash
cd ticket-management-backend
./mvnw spring-boot:run
```

```bash
cd frontend
npm ci
npm start
```

Angular chạy ở `http://localhost:4200`, backend ở `http://localhost:8080`, Keycloak ở `http://localhost:8081`. Endpoint upload cần Cloudinary; các chức năng đăng nhập/đăng ký/đặt lại mật khẩu phụ thuộc cấu hình realm và SMTP Keycloak.

## 12. Việc cần làm trước khi nghiệm thu

- Cấu hình PostgreSQL, Keycloak realm/client/roles, tài khoản ADMIN, Cloudinary và SMTP theo môi trường thực tế.
- Chạy backend và frontend trên máy đích; nếu `npm ci` báo package native sai hệ điều hành, cài dependencies ngay trong môi trường đang chạy app (không dùng `node_modules` copy từ Windows sang Linux/WSL).
- Điền biến database, Keycloak Admin API, Cloudinary và `APP_CORS_ALLOWED_ORIGINS` theo máy chủ.
- Chạy Flyway migrations khi khởi động backend lần đầu và kiểm tra dữ liệu trên DB đích.
- Kiểm tra luồng theo từng role trên môi trường tích hợp: Maker tạo/sửa/gửi event, Checker xử lý, khách đặt/hủy/đề nghị hoàn tiền, Checker/Admin xử lý refund.
- `backup_branch` là branch hiện tại. Repository hiện có `main` nhưng chưa có `develop`; việc tạo `develop` và mở PR cần được thực hiện theo quy trình Git của nhóm.
- Jasper Import/Export, Message Queue/Cache và Design Pattern được để lại ngoài phạm vi theo yêu cầu.
