# TechCare — Ứng dụng

## Nền tảng đã tạo

- Spring Boot 3.5.x, Java 25 LTS, Maven.
- Thymeleaf, Spring Security, Spring Data JPA, Validation, MySQL Connector/J.
- Trang chủ, đăng ký CUSTOMER, đăng nhập qua email; mật khẩu được mã hóa BCrypt.
- Security áp dụng các route CUSTOMER/STAFF/ADMIN theo TDD; CSRF giữ mặc định.
- JPA chỉ kiểm tra schema bằng `ddl-auto=validate`, không tự sửa database.
- Danh mục dịch vụ công khai: `GET /services`.
- Thiết bị khách hàng: `GET /customer/devices`, `GET/POST /customer/devices/new`.
- Booking khách hàng: `GET /customer/bookings`, `GET/POST /customer/bookings/new`; tạo booking `PENDING` và kiểm tra thiết bị thuộc chính khách hàng.
- Booking STAFF: `GET /staff/bookings`; tiếp nhận tạo repair order và history ban đầu trong cùng transaction, từ chối bắt buộc có lý do.
- Trang nhân viên: `GET /staff`; điều hướng tới hàng đợi booking và phiếu sửa chữa.
- Repair STAFF: `GET /staff/repair-orders`; phân công STAFF active, ghi chẩn đoán/báo giá, cập nhật trạng thái, final cost và thanh toán thủ công.
- Customer theo dõi booking/order, chỉ hủy booking PENDING, và quyết định báo giá của order mình.
- **Giả định cần nhóm xác nhận (D-09):** hiện chỉ hoàn tất order khi final cost đã ghi và payment `PAID`.
- Thời gian khách nhập theo múi giờ Việt Nam; booking lưu UTC theo quy ước database.

Spring Boot 3.5.16 yêu cầu Java 17 trở lên và hỗ trợ Java 25. Project đặt Java 25 làm phiên bản biên dịch; máy hiện có JDK 25 LTS và Maven 3.10.0.

## Chuẩn bị tài khoản database

Không dùng `root` trong ứng dụng. Trong MySQL Workbench, mở **Administration → Users and Privileges → Add Account** và tạo:

- User name: `techcare_app`
- Host: `localhost`
- Một mật khẩu riêng do bạn tự đặt
- Schema Privileges: chỉ cấp `SELECT`, `INSERT`, `UPDATE`, `DELETE` trên schema `techcare`

Không gửi hoặc commit mật khẩu. Bảng được tạo trước bằng `database/schema.sql`, nên tài khoản ứng dụng không cần quyền tạo/xóa bảng.

## Cấu hình chạy local

Đặt các biến môi trường trước khi chạy:

```text
DB_URL=jdbc:mysql://localhost:3306/techcare?serverTimezone=UTC&characterEncoding=UTF-8
DB_USERNAME=techcare_app
DB_PASSWORD=<mật khẩu bạn tự đặt>
```

Mở thư mục này bằng IntelliJ IDEA và nạp `pom.xml` như Maven project. Sau khi Maven được cài/IDE tải dependency, chạy `vn.techcare.TechCareApplication`.

Signup công khai chỉ tạo CUSTOMER. ADMIN tạo STAFF/CUSTOMER tại `/admin/users`; role ADMIN đầu tiên cần bootstrap một lần qua Workbench.

## Dữ liệu dịch vụ mẫu

Nếu danh mục dịch vụ đang trống, mở `../database/seed-demo.sql` trong MySQL Workbench và chạy một lần bằng tài khoản có quyền ghi vào schema `techcare`. Script chỉ thêm các dịch vụ minh họa và chạy lặp lại an toàn.

## Tài khoản quản trị đầu tiên

1. Tạo tài khoản CUSTOMER qua `/register`.
2. Trong MySQL Workbench bằng tài khoản quản trị database, chạy lệnh sau và thay email bằng email vừa đăng ký:

```sql
UPDATE techcare.users SET role = 'ADMIN' WHERE email = 'email-cua-ban@example.com';
```

3. Đăng xuất rồi đăng nhập lại để phiên mới nhận role ADMIN. Từ `/admin/users`, tạo các tài khoản STAFF; không đăng ký STAFF/ADMIN công khai.

## Thử luồng khách hàng hiện có

1. Mở `/register`, tạo tài khoản rồi đăng nhập.
2. Mở `/customer/devices/new` và thêm thiết bị của bạn.
3. Mở `/customer/bookings/new`, chọn thiết bị, dịch vụ, thời gian tương lai và mô tả lỗi.
4. Xem yêu cầu tại `/customer/bookings`; trạng thái ban đầu là `PENDING`.

Các phần tiếp theo: xác nhận build/JPA trên IntelliJ sau source mới, kiểm tra acceptance flow end-to-end, và bổ sung chỉnh role người dùng theo quyền ADMIN nếu nhóm cần.
