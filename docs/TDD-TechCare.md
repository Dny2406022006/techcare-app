# TechCare — Tài liệu thiết kế kỹ thuật (TDD)

**Phiên bản:** 1.0 · **Ngày:** 14/11/2026 · **Trạng thái:** Nhóm đã xác nhận các mặc định tại Mục 1.1

> TDD cụ thể hóa SRS cho MVP Java/Spring MVC. Các mục **[CHỐT TRƯỚC KHI CODE]** có mặc định đề xuất để nhóm có thể duyệt trong buổi thống nhất đầu tiên. Tài liệu không giả định repository source đã tồn tại; khi source được tạo, giữ nguyên quy ước có sẵn nếu khác.

## 1. Mục tiêu thiết kế

- Một ứng dụng Spring Boot MVC, Thymeleaf render phía máy chủ, MySQL.
- Tách trách nhiệm controller/service/repository rõ ràng; không tạo abstraction hoặc API riêng chưa cần.
- Bảo vệ quyền theo vai trò và quyền sở hữu bản ghi tại server.
- Duy trì nhất quán giữa booking, repair order, status history và payment.
- Giữ 8 bảng SRS đề xuất; `reviews` là phần tùy chọn.

### 1.1 Quyết định khởi tạo đề xuất

| ID | Mặc định cho MVP | Trạng thái |
|---|---|---|
| TD-01 | Java 25 LTS; Spring Boot 3.x tương thích Java đã chọn. | Đã xác nhận |
| TD-02 | Một role STAFF dùng cho cả lễ tân và kỹ thuật viên; chỉ ADMIN phân quyền và tạo STAFF. | Đã xác nhận |
| TD-03 | Tách `bookings.status` và `repair_orders.status`; booking: PENDING, CONFIRMED, CANCELLED; repair: CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED. | Đã xác nhận |
| TD-04 | Booking bị từ chối dùng CANCELLED và lưu `decision_note`, `decided_by`, `decided_at`. | Đã xác nhận |
| TD-05 | Khách duyệt báo giá trước IN_PROGRESS; lưu `quote_status`, `quote_decided_at`, `quote_decided_by` trên repair_orders. | Đã xác nhận |
| TD-06 | Một payment/order; payment status `UNPAID`, `PAID`; không hỗ trợ trả nhiều lần/hoàn tiền. | Đã xác nhận |
| TD-07 | CUSTOMER chỉ hủy booking PENDING. STAFF/ADMIN được hủy CONFIRMED trước khi sửa và cần lý do. | Đã xác nhận |
| TD-08 | Tiền VND `DECIMAL(12,0)`; lưu DATETIME UTC, hiển thị Asia/Ho_Chi_Minh. | Đã xác nhận |
| TD-09 | Không đưa review vào vòng đầu; không tạo UI/bảng review cho tới khi nhóm chọn lại. | Đã xác nhận |

Các mặc định trên được người dùng xác nhận ngày 14/11/2026. Nếu nhóm thay đổi lựa chọn, cập nhật TDD và SRS trước khi chia task code.

## 2. Kiến trúc triển khai

```mermaid
flowchart TB
  Browser[Trình duyệt] -->|GET/POST + session cookie + CSRF| MVC[Spring MVC Controller]
  MVC --> Form[Form DTO + Bean Validation]
  MVC --> Service[Service nghiệp vụ @Transactional]
  Service --> Repo[Spring Data JPA Repository]
  Repo --> DB[(MySQL / InnoDB)]
  MVC --> View[Thymeleaf + Bootstrap]
  View --> Browser
  Sec[Spring Security Filter Chain] -. xác thực / role / CSRF .-> MVC
```

### 2.1 Luồng request

1. Security filter xử lý session, xác thực, role và CSRF trước controller.
2. Controller nhận Form/DTO có validation; không bind trực tiếp entity cho form ghi.
3. Controller gọi service; service xác minh actor/ownership, luật trạng thái và chạy transaction khi có nhiều thay đổi.
4. Repository đọc/ghi entity. Ràng buộc DB là lớp bảo vệ cuối cùng cho unique/FK/not-null.
5. GET trả Thymeleaf view; POST thành công dùng Post/Redirect/Get. POST lỗi validation trả form cùng lỗi từng trường và dữ liệu an toàn.

### 2.2 Nguyên tắc giao tiếp

- Ứng dụng dùng server-rendered HTML; không xây REST API hay SPA cho MVP.
- Thao tác ghi dùng `POST`; link GET không gây thay đổi dữ liệu. CSRF bật cho mọi form ghi.
- Dùng session cookie mặc định của Spring Security; cấu hình `HttpOnly`, `SameSite=Lax`, `Secure` khi chạy HTTPS. Local HTTP cần profile dev rõ ràng.
- Lỗi validation/trạng thái hiển thị tiếng Việt. Log nội bộ không ghi password/hash/token.

## 3. Package và lớp

Thay `<base-package>` theo package name thật của nhóm. Feature package tự chứa controller/service/repository/entity/form; không tạo module Maven con.

```text
<base-package>/
  TechCareApplication.java
  config/
    SecurityConfig.java
    WebConfig.java                 # chỉ khi cần cấu hình locale/timezone
  common/
    exception/                     # NotFoundException, ForbiddenException, InvalidTransitionException
    web/GlobalExceptionHandler.java
  user/
    User.java, UserRepository.java, UserService.java
    AuthController.java, AccountAdminController.java
    form/RegisterForm.java, ProfileForm.java, UserAdminForm.java
  servicecatalog/
    ServiceItem.java, ServiceItemRepository.java, ServiceCatalogService.java
    ServiceController.java, AdminServiceController.java, form/ServiceForm.java
  device/
    Device.java, DeviceRepository.java, DeviceService.java, DeviceController.java
    form/DeviceForm.java
  booking/
    Booking.java, BookingRepository.java, BookingService.java
    CustomerBookingController.java, StaffBookingController.java, form/BookingForm.java
  repair/
    RepairOrder.java, RepairOrderRepository.java, OrderHistory.java, OrderHistoryRepository.java
    RepairService.java, CustomerOrderController.java, StaffRepairController.java
    form/DiagnosisForm.java, AssignmentForm.java, StatusForm.java, QuoteDecisionForm.java
  payment/
    Payment.java, PaymentRepository.java, PaymentService.java, StaffPaymentController.java
    form/PaymentForm.java
  review/                            # chỉ tạo khi nhóm duyệt review
  dashboard/
    AdminDashboardController.java, DashboardService.java
  templates/
    layout/, auth/, services/, customer/, staff/, admin/, error/
```

**Quy ước lớp:** Controller điều phối HTTP/view; Service chứa quy tắc và `@Transactional`; Repository truy vấn; Entity ánh xạ bảng; Form chỉ chứa field cần nhận từ client. Không thêm interface Service nếu chỉ có một implementation. Các liên kết JPA ưu tiên `@ManyToOne` từ phía con; tránh hai chiều trừ khi có use case cần rõ ràng.

## 4. Thiết kế database

### 4.1 Quy ước vật lý

- MySQL/InnoDB, `utf8mb4`; schema mặc định `techcare`.
- ID: `BIGINT UNSIGNED AUTO_INCREMENT`; PK tên `id`.
- Entity/table/column dùng snake_case trong DB; Java dùng UpperCamelCase/camelCase.
- Tiền: `DECIMAL(12,0)` VND, không dùng `float/double`.
- Thời gian: `DATETIME` lưu UTC; ứng dụng hiển thị Asia/Ho_Chi_Minh. Cấu hình connector/JVM một lần, không chuyển đổi lặp.
- FK mặc định `ON DELETE RESTRICT`; dữ liệu lịch sử không xóa cứng. Service/user bị ngừng dùng `active=false`.
- Enum lưu `VARCHAR`, map bằng `EnumType.STRING`; không lưu ordinal.
- Tất cả bảng có `created_at`; bảng thay đổi thường xuyên có `updated_at`. Tự động gán ở service/JPA callback đơn giản.
- Có thể dùng `spring.jpa.hibernate.ddl-auto=update` khi dựng demo ban đầu; trước khi chia sẻ DB, chốt schema và chuyển sang `validate` + file SQL versioned nếu nhóm cần migration. Không để nhiều thành viên tự thay schema trong DB dùng chung.

### 4.2 Bảng, PK/FK/unique và nullable

Chi tiết dưới đây là hợp đồng code đề xuất; cột đánh dấu **[MỚI/DUYỆT]** là bổ sung để yêu cầu của SRS có thể thực hiện được.

| Bảng | Cột và kiểu | Ràng buộc/ghi chú |
|---|---|---|
| `users` | `id BIGINT UNSIGNED`; `full_name VARCHAR(120)`; `email VARCHAR(254)`; `password_hash VARCHAR(255)`; `phone VARCHAR(30) NULL`; `role VARCHAR(20)`; `active BOOLEAN`; `created_at`, `updated_at DATETIME` | PK id; UQ email (lưu email chuẩn hóa lowercase); NN full_name/email/password_hash/role/active/timestamps. Role: CUSTOMER/STAFF/ADMIN. |
| `services` | `id`; `name VARCHAR(120)`; `description TEXT NULL`; `base_price DECIMAL(12,0)`; `active BOOLEAN`; timestamps | PK; UQ name đề xuất; NN name/base_price/active/timestamps; CHECK base_price >= 0. Không xóa cứng khi đã được booking tham chiếu. |
| `devices` | `id`; `customer_id BIGINT UNSIGNED`; `device_name VARCHAR(100)`; `model VARCHAR(120) NULL`; `serial_number VARCHAR(120) NULL`; timestamps | PK; FK customer_id→users.id, NN/index; NN device_name/timestamps. Serial không UQ trong MVP. Role chủ phải là CUSTOMER (kiểm tra service). |
| `bookings` | `id`; `customer_id`, `device_id`, `service_id BIGINT UNSIGNED`; `requested_at DATETIME`; `fault_description TEXT`; `status VARCHAR(20)`; `decision_note VARCHAR(1000) NULL` **[MỚI/DUYỆT]**; `decided_by BIGINT UNSIGNED NULL` **[MỚI/DUYỆT]**; `decided_at DATETIME NULL` **[MỚI/DUYỆT]**; timestamps | PK; FK lần lượt tới users/devices/services và users(decided_by); NN customer/device/service/time/description/status/created_at. Index customer+created_at, status+created_at. Enum PENDING/CONFIRMED/CANCELLED. Service kiểm tra customer_id == devices.customer_id. |
| `repair_orders` | `id`; `booking_id BIGINT UNSIGNED`; `technician_id BIGINT UNSIGNED NULL`; `diagnosis TEXT NULL`; `repair_note TEXT NULL`; `estimated_cost`, `final_cost DECIMAL(12,0) NULL`; `status VARCHAR(20)`; `quote_status VARCHAR(20) NULL` **[MỚI/DUYỆT]**; `quote_decided_at DATETIME NULL` **[MỚI/DUYỆT]**; `quote_decided_by BIGINT UNSIGNED NULL` **[MỚI/DUYỆT]**; timestamps | PK; FK booking_id→bookings.id UQ NN; FK technician_id/quote_decided_by→users.id; NN status/timestamps; index technician/status. Repair status CONFIRMED/IN_PROGRESS/COMPLETED/CANCELLED. quote_status PENDING/APPROVED/REJECTED nếu áp dụng; quyết định cuối cần actor và thời điểm. Cost NULL tới khi có dữ liệu, nếu có thì >=0. |
| `order_history` | `id`; `repair_order_id BIGINT UNSIGNED`; `changed_by BIGINT UNSIGNED`; `old_status VARCHAR(20) NULL`; `new_status VARCHAR(20)`; `note VARCHAR(1000) NULL`; `created_at DATETIME` | PK; FK order/user NN; index order_id+created_at; new_status NN. Một dòng cho mỗi chuyển trạng thái repair; không dùng thay audit booking decision nếu booking chưa có order. |
| `payments` | `id`; `repair_order_id BIGINT UNSIGNED`; `amount DECIMAL(12,0)`; `method VARCHAR(30)`; `status VARCHAR(20)`; `paid_at DATETIME NULL`; timestamps | PK; FK order UQ NN (một payment/order MVP); NN amount/method/status/timestamps; CHECK amount>=0. Status UNPAID/PAID; method CASH/TRANSFER/OTHER. `paid_at` có giá trị khi PAID. |
| `reviews` (tùy chọn) | `id`; `repair_order_id BIGINT UNSIGNED`; `customer_id BIGINT UNSIGNED`; `rating TINYINT UNSIGNED`; `comment VARCHAR(1000) NULL`; `created_at DATETIME` | PK; FK order UQ NN, FK customer NN; rating NN/check 1..5; ownership và order COMPLETED kiểm tra ở service. Nếu bỏ review thì không tạo bảng/package/UI. |

**Cardinality:** users 1:N devices, bookings, history actor, reviews; services 1:N bookings; devices 1:N bookings; bookings 1:0..1 repair_orders; users 0..1 technician: N orders; repair_orders 1:N order_history; repair_orders 1:0..1 payments/reviews.

```mermaid
erDiagram
  USERS ||--o{ DEVICES : owns
  USERS ||--o{ BOOKINGS : requests
  SERVICES ||--o{ BOOKINGS : selected_for
  DEVICES ||--o{ BOOKINGS : used_for
  BOOKINGS ||--o| REPAIR_ORDERS : may_create
  USERS o|--o{ REPAIR_ORDERS : technician
  REPAIR_ORDERS ||--o{ ORDER_HISTORY : records
  USERS ||--o{ ORDER_HISTORY : changes
  REPAIR_ORDERS ||--o| PAYMENTS : has
  REPAIR_ORDERS ||--o| REVIEWS : may_receive
  USERS ||--o{ REVIEWS : writes
```

### 4.3 Quyết định tính nhất quán

- `bookings.customer_id` trùng thông tin có thể suy ra từ device nhưng được giữ để query scope nhanh/rõ. Service bắt buộc xác minh device thuộc customer; không tin ID client. Composite FK có thể bổ sung nếu nhóm đã quen MySQL composite key.
- `repair_orders.booking_id UNIQUE` ngăn nhận booking lặp ở DB. Service vẫn cần xử lý `DataIntegrityViolationException` thành thông báo “yêu cầu đã được xử lý”.
- `payments.repair_order_id UNIQUE` giữ hợp đồng một payment/order; ghi đè trạng thái payment được phép, tạo bản ghi thứ hai không được phép.
- Dùng `decision_note/decided_by/decided_at` để từ chối/hủy booking có lý do và actor; nếu nhóm không duyệt cột mới thì phải bỏ yêu cầu lưu lý do/actor khỏi flow.
- Quote approval đề xuất là cột trên repair order, không thêm bảng thứ chín. Nếu không cần xác nhận thật, bỏ cột và để nhân viên chuyển sang IN_PROGRESS.
- Review là tùy chọn. Không để bảng trống làm phát sinh code chưa dùng.

## 5. Enum và quy tắc trạng thái

```text
Role: CUSTOMER | STAFF | ADMIN
BookingStatus: PENDING | CONFIRMED | CANCELLED
RepairStatus: CONFIRMED | IN_PROGRESS | COMPLETED | CANCELLED
QuoteStatus: PENDING | APPROVED | REJECTED (nếu triển khai duyệt báo giá)
PaymentStatus: UNPAID | PAID
PaymentMethod: CASH | TRANSFER | OTHER
```

Chuyển trạng thái chỉ qua method service; không nhận `old_status` từ form.

| Đối tượng | Chuyển hợp lệ | Actor | Điều kiện |
|---|---|---|---|
| Booking | PENDING→CONFIRMED | STAFF/ADMIN | Tạo đúng một repair order và history ban đầu trong cùng transaction. |
| Booking | PENDING→CANCELLED | CUSTOMER chủ booking hoặc STAFF/ADMIN | CUSTOMER hủy PENDING; STAFF/ADMIN ghi lý do nếu từ chối. |
| Booking | CONFIRMED→CANCELLED | STAFF/ADMIN đề xuất | Chỉ trước khi repair bắt đầu, cần lý do; nhóm duyệt chính sách. |
| Repair | CONFIRMED→IN_PROGRESS | STAFF/ADMIN | Nếu bật quote approval thì `quote_status=APPROVED`. |
| Repair | IN_PROGRESS→COMPLETED | STAFF/ADMIN | Có final_cost; payment gate theo quyết định nhóm. |
| Repair | CONFIRMED/IN_PROGRESS→CANCELLED | STAFF/ADMIN | Ghi lý do; không cho hủy COMPLETED. |

Trạng thái đích hiện tại không đổi thì trả lỗi nghiệp vụ (trừ thao tác hủy lặp có chính sách idempotent). Không cho transition từ `COMPLETED`/`CANCELLED`. Tạo initial history cho order với old_status NULL, new_status CONFIRMED.

## 6. Route contract

Tất cả trang HTML; form ghi dùng POST và CSRF. Tên route là hợp đồng chung đề xuất, các thành viên không tự đổi khi chưa trao đổi.

| Method | Route | Quyền | Xử lý |
|---|---|---|---|
| GET | `/` | Public | Trang chủ; dịch vụ nổi bật hoặc điều hướng catalogue. |
| GET | `/services` | Public | Danh sách dịch vụ active. |
| GET | `/services/{serviceId}` | Public | Chi tiết dịch vụ active. |
| GET, POST | `/register` | Public | Form và tạo CUSTOMER. POST không nhận role. |
| GET, POST | `/login` | Public | Trang login / Spring Security form login. |
| POST | `/logout` | Đã đăng nhập | Hủy session (CSRF bắt buộc). |
| GET | `/customer/profile` | CUSTOMER | Xem hồ sơ mình. |
| POST | `/customer/profile` | CUSTOMER | Cập nhật hồ sơ mình. |
| GET | `/customer/devices` | CUSTOMER | Danh sách thiết bị mình. |
| GET, POST | `/customer/devices/new` | CUSTOMER | Form / tạo thiết bị. |
| GET, POST | `/customer/devices/{deviceId}/edit` | CUSTOMER chủ | Form / cập nhật thiết bị. |
| POST | `/customer/devices/{deviceId}/delete` | CUSTOMER chủ | Xóa nếu chưa được tham chiếu; nếu có booking thì từ chối. |
| GET | `/customer/bookings` | CUSTOMER | Danh sách booking của mình. |
| GET, POST | `/customer/bookings/new` | CUSTOMER | Form / tạo booking PENDING. |
| GET | `/customer/bookings/{bookingId}` | CUSTOMER chủ | Chi tiết booking, order nếu đã tạo. |
| POST | `/customer/bookings/{bookingId}/cancel` | CUSTOMER chủ | Hủy booking đủ điều kiện. |
| GET | `/customer/orders/{orderId}` | CUSTOMER sở hữu booking | Chi tiết repair, history, payment/final cost. |
| GET | `/staff/bookings` | STAFF, ADMIN | Hàng đợi booking. |
| GET | `/staff/bookings/{bookingId}` | STAFF, ADMIN | Chi tiết tiếp nhận. |
| POST | `/staff/bookings/{bookingId}/accept` | STAFF, ADMIN | Xác nhận và tạo order transactionally. |
| POST | `/staff/bookings/{bookingId}/reject` | STAFF, ADMIN | Từ chối, bắt buộc decision_note. |
| GET | `/staff/repair-orders` | STAFF, ADMIN | Danh sách order vận hành. |
| GET | `/staff/repair-orders/{orderId}` | STAFF, ADMIN | Chi tiết order/history. |
| POST | `/staff/repair-orders/{orderId}/assignment` | STAFF, ADMIN | Gán user có role STAFF đang active. |
| POST | `/staff/repair-orders/{orderId}/diagnosis` | STAFF, ADMIN | Ghi chẩn đoán/ước tính/ghi chú. |
| POST | `/customer/orders/{orderId}/quote-decision` | CUSTOMER sở hữu booking | Chỉ dùng nếu bật quote approval; khách tự chấp thuận/từ chối báo giá của mình. |
| POST | `/staff/repair-orders/{orderId}/status` | STAFF, ADMIN | Chuyển status hợp lệ và append history. |
| POST | `/staff/repair-orders/{orderId}/payment` | STAFF, ADMIN | Tạo/cập nhật payment duy nhất và final_cost. |
| GET | `/admin` | ADMIN | Tổng quan số lượng/doanh thu theo định nghĩa. |
| GET, POST | `/admin/services/new` | ADMIN | Tạo dịch vụ. |
| GET, POST | `/admin/services/{serviceId}/edit` | ADMIN | Sửa dịch vụ. |
| POST | `/admin/services/{serviceId}/deactivate` | ADMIN | Ngừng hiển thị dịch vụ. |
| GET | `/admin/users` | ADMIN | Danh sách/tìm kiếm user. |
| GET, POST | `/admin/users/new` | ADMIN | Tạo CUSTOMER/STAFF; role admin chỉ cấp từ màn quản trị bảo vệ. |
| GET, POST | `/admin/users/{userId}/edit` | ADMIN | Cập nhật role/active theo chính sách. |
| POST | `/admin/users/{userId}/deactivate` | ADMIN | Vô hiệu hóa, không xóa lịch sử. |
| GET, POST | `/customer/orders/{orderId}/review` | CUSTOMER sở hữu, order COMPLETED | Chỉ tạo nếu review được duyệt; tối đa một. |

### 6.1 Quy tắc HTTP và phản hồi

- POST hợp lệ → redirect `303` tới trang kết quả hoặc danh sách; ngăn submit lặp do refresh.
- Validation form → render lại cùng trang, status 200, có lỗi ở trường; không lưu dữ liệu.
- Chưa đăng nhập → redirect login cho HTML.
- Không đủ role → 403; không tồn tại/không sở hữu bản ghi → 404 để không tiết lộ bản ghi người khác.
- Transition không hợp lệ/booking đã xử lý → thông báo nghiệp vụ trên trang, không cập nhật DB.
- Tên route/template/field form được ghi trong pull request hoặc nhóm chat trước khi module khác phụ thuộc.

## 7. Thiết kế bảo mật

### 7.1 Xác thực

- Dùng Spring Security form login và session; `PasswordEncoder` BCrypt mặc định của Spring (không tự hash).
- `UserDetailsService` tải user theo email đã chuẩn hóa; chỉ user `active=true` đăng nhập.
- Session fixation protection mặc định; logout POST invalidates session và xóa cookie.
- Signup chỉ map allowlist field (`fullName`, `email`, `password`, `phone`); gán role CUSTOMER ở service. Không bind `role`, `active`, `password_hash` từ request.
- Không seed password mặc định trong source dùng chung. Dữ liệu demo tạo bằng hướng dẫn local/biến môi trường hoặc yêu cầu đổi mật khẩu.

### 7.2 Phân quyền HTTP

| Pattern | Quyền |
|---|---|
| `/`, `/services/**`, `/register`, `/login`, CSS/JS/static | `permitAll` |
| `/customer/**` | `hasRole("CUSTOMER")` |
| `/staff/**` | `hasAnyRole("STAFF","ADMIN")` |
| `/admin/**` | `hasRole("ADMIN")` |
| Còn lại | authenticated (hoặc 404 route không tồn tại) |

Trong Spring Security `hasRole("ADMIN")` tương ứng authority `ROLE_ADMIN`; thống nhất converter/seed role một kiểu, không trộn `ADMIN` và `ROLE_ADMIN`.

### 7.3 Kiểm tra quyền sở hữu (IDOR)

- Không lấy `customer_id` từ form/query làm căn cứ; lấy user hiện tại từ `Authentication`/principal.
- Service truy vấn scope owner trực tiếp, ví dụ `findByIdAndCustomerId(orderId, currentUserId)`; nếu không tìm thấy trả not found.
- Device ID trên BookingForm phải được tải theo `deviceId + currentCustomerId`; service đối chiếu cùng customer.
- CUSTOMER xem order bằng cách join qua booking.customer_id; không dựa vào việc URL đã qua route role.
- Review phải chứng minh order thuộc customer và status COMPLETED trong transaction tạo review.
- STAFF chỉ thao tác order nghiệp vụ; ADMIN mới có quản trị user/service. Ghi actor ID từ principal, không từ hidden form field.

### 7.4 Web security và dữ liệu

- CSRF bật; form Thymeleaf thêm token tự động; không dùng GET cho mutation.
- Thymeleaf auto-escape; không dùng `th:utext` cho nội dung do người dùng nhập.
- Bean Validation + kiểm tra lại service cho rule liên bảng/ownership/transition.
- Không trả stack trace, SQL, password hash hoặc thông tin xác thực trong view/log.
- Cấu hình cookie session `HttpOnly`, `SameSite=Lax`; `Secure` bật khi HTTPS.
- Không cần CORS policy cho MVP vì không có client khác origin.

## 8. Luồng nghiệp vụ và transaction

### 8.1 Tạo booking

`CustomerBookingController` validate `BookingForm` → `BookingService.create(currentUserId, form)` tải Device thuộc current user và Service active → tạo booking PENDING → commit → redirect chi tiết. Không kiểm tra lịch trống; `requested_at` chỉ là thời gian khách đề xuất.

### 8.2 Nhận booking và tạo order

Trong một `@Transactional`:

1. Load booking; yêu cầu status PENDING.
2. Set CONFIRMED, actor/time.
3. Tạo repair order với booking unique, status CONFIRMED, technician nullable.
4. Tạo order_history ban đầu `old_status=NULL`, `new_status=CONFIRMED`, actor/time.
5. Commit. Nếu unique/FK lỗi, rollback cả booking và order; trả thông báo đã xử lý.

Từ chối không tạo order; cập nhật booking CANCELLED và decision_note/actor/time. Vì chưa có order nên `order_history` không ghi sự kiện booking.

### 8.3 Quote approval (nếu được duyệt)

Staff lưu chẩn đoán + estimated_cost và đặt quote_status PENDING. Khách chỉ xem quote của mình và POST APPROVED/REJECTED. Khi APPROVED, cho phép repair CONFIRMED → IN_PROGRESS. Nếu REJECTED, nhân viên xử lý hủy hoặc cập nhật báo giá; không tự bắt đầu sửa. Nếu nhóm không triển khai quyết định qua hệ thống, bỏ cột/status và ghi rõ trong SRS.

### 8.4 Status và history

`RepairService.transition(orderId, actorId, target, note)` load order, kiểm tra actor/service policy, kiểm tra cặp trạng thái hợp lệ, lưu `old`, đổi `status`, thêm history trong cùng transaction. Không nhận old status từ browser. History là append-only qua ứng dụng.

### 8.5 Payment và hoàn tất

Staff lưu final_cost và payment trong cùng transaction. Nếu payment row chưa có thì insert, nếu đang UNPAID thì cập nhật row duy nhất; không sửa giao dịch đã PAID. `paid_at` chỉ có khi status PAID. **Giả định triển khai, chưa phải quyết định nhóm:** hiện order chỉ COMPLETED sau `final_cost != null` và payment PAID theo mặc định đề xuất. Nhóm cần xác nhận D-09 trước khi xem đây là quy tắc chốt; nếu cho công nợ thì bỏ payment gate và ghi nhận trong UI.

## 9. Validation và lỗi

| Form | Validation tối thiểu |
|---|---|
| Register | Tên bắt buộc ≤120; email hợp lệ ≤254 và chuẩn hóa; mật khẩu theo chính sách nhóm; phone ≤30. |
| Profile | Tên bắt buộc; phone optional ≤30. Không nhận role/active. |
| Device | device_name bắt buộc ≤100; model ≤120; serial ≤120; ownership lấy từ principal. |
| Booking | service/device ID bắt buộc; requested_at hợp lệ và không ở quá khứ; fault_description bắt buộc, có giới hạn ký tự (đề xuất 4.000). |
| Service | name bắt buộc ≤120; description có giới hạn; base_price ≥0 và tối đa 12 chữ số. |
| Diagnosis/quote | diagnosis/repair_note theo giới hạn; estimated_cost ≥0 hoặc null; assignee phải STAFF active. |
| Status | Target phải thuộc enum; transition kiểm tra service; note ≤1.000. |
| Payment | amount ≥0, method/status thuộc enum; paid_at bắt buộc khi PAID; final_cost không âm. |
| Review (tùy chọn) | rating 1..5; comment ≤1.000; order COMPLETED và thuộc principal. |

Lỗi người dùng hiển thị tiếng Việt ngắn; lỗi dự kiến (not found, forbidden, duplicate, invalid state) dùng exception/domain result có handler chung. Không bắt lỗi tổng quát để trả “thành công”.

## 10. Cấu hình môi trường và khởi tạo source

### 10.1 Cấu hình local

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/techcare?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
spring.thymeleaf.cache=false
```

Không commit mật khẩu thật. Nếu team dùng `.env`, đừng giả định Spring Boot tự đọc file đó; dùng IDE env config hoặc thư viện đã được nhóm chấp thuận. Cấu hình dev/prod tách bằng profile khi cần. Sau khi schema ổn định, đặt `ddl-auto=validate`.

### 10.2 Lệnh khởi động chuẩn

1. Cả nhóm xác nhận Java version và Spring Boot version tương thích.
2. Tạo một Spring Boot Maven project duy nhất với dependencies: Spring Web, Thymeleaf, Spring Data JPA, Spring Security, Validation, MySQL Driver.
3. Tạo database `techcare` UTF-8; đặt `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` trong cấu hình local.
4. Tạo package base và bảng/entity theo schema đã duyệt; chạy app để Hibernate tạo/cập nhật schema local.
5. Tạo seed ADMIN/STAFF demo an toàn; không commit credential sử dụng thật.
6. Mỗi module tích hợp vào cùng app; chỉ một người/nhánh quản lý thay đổi schema dùng chung tại một thời điểm.

## 11. Phân công module và hợp đồng tích hợp

| Thành viên | Gói sở hữu | Điểm giao tiếp |
|---|---|---|
| 1 | `user`, `security`, `config` | Principal/current user, `Role`, auth routes, provisioning ADMIN/STAFF. |
| 2 | `servicecatalog`, `device` | `ServiceItem`, `Device`, queries chỉ lấy active/owned; tên form thống nhất. |
| 3 | `booking` | `BookingStatus`, create/list/owner checks; gọi `RepairService` hoặc event nội bộ tại use case accept đã thống nhất. |
| 4 | `repair` | `RepairOrder`, `RepairStatus`, history, transition/assignment/diagnosis/quote service contract. |
| 5 | `payment`, `dashboard`, hỗ trợ tích hợp | Payment enum/service, tổng hợp số liệu; không tự đổi schema/payment policy. |

Mọi thành viên: commit nhỏ, feature branch, không commit secret; route/entity/status thay đổi cần báo các module phụ thuộc trước khi merge. Dùng cùng MySQL local và cách chạy chung; tích hợp liên tục, không đợi cuối kỳ.

## 12. Thứ tự tạo source đề xuất

1. Chốt các TD-01..TD-09 ảnh hưởng schema/flow; ghi quyết định vào SRS/TDD.
2. Khởi tạo project và package gốc; đảm bảo app trống chạy được với DB.
3. Thống nhất enum, entity/FK và schema; seed role/tài khoản demo.
4. Dựng layout + Security (login, logout, route rules, CUSTOMER-only signup).
5. Hoàn thiện catalogue/device/booking, sau đó intake tạo order/history transaction.
6. Làm assignment/diagnosis/quote/status; tiếp đến payment/completion.
7. Làm customer tracking/admin summary; review chỉ khi được chọn.
8. Chạy acceptance flow SRS theo từng tích hợp; cập nhật hướng dẫn setup/demo.

## 13. Rủi ro và điểm cần nhóm xác nhận

- Từ chối/hủy cần lý do nhưng schema SRS ban đầu chưa có chỗ lưu actor/lý do: duyệt cột booking đề xuất.
- Quote approval có trong workflow nhưng chưa có cột/status: duyệt thiết kế hoặc bỏ bước bằng quyết định minh bạch.
- Một payment/order không hỗ trợ chia lần/refund; nếu cần sẽ phải đổi unique/quan hệ và scope.
- Tên route, field, enum và package phải thống nhất trước khi các thành viên code song song.
- Phiên bản Spring Boot, múi giờ và chính sách hoàn tất khi chưa trả tiền cần được chốt.

## 14. Definition of Ready để bắt đầu code

- [ ] Chọn Java và Spring Boot version.
- [ ] Duyệt bảng/field **[MỚI/DUYỆT]**, currency, timezone, review, payment policy.
- [ ] Chốt enums và status transitions.
- [ ] Chốt route table và phân công owner.
- [ ] Tạo project/DB local, chạy ứng dụng rỗng, chia sẻ hướng dẫn setup.
- [ ] Bảo đảm source không có password/secret; signup không nhận role.

Sau khi checklist này được duyệt, các thành viên có thể tạo feature branch theo module mà không phải tự suy đoán route/schema/security.
