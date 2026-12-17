# Hướng dẫn Kiến trúc UI/UX Java Swing & Cài đặt Database

Tài liệu này giải thích cách thiết kế giao diện **100% thuần Java (Java Swing)** của dự án TechCare để phục vụ thuyết trình, bảo vệ và mở rộng chức năng trong môn **Công Nghệ Java**.

---

## 1. Nguyên tắc thiết kế UI/UX thuần Java

Dự án loại bỏ hoàn toàn HTML, CSS, JavaScript và Web Server (Tomcat), chuyển sang mô hình **Rich Desktop Client** chạy trực tiếp trên JVM:

1. **Một cửa sổ chính duy nhất (`Single-Window Navigation`):**
   - Tránh mở tràn lan nhiều cửa sổ `JFrame` gây rối cho người dùng.
   - Lớp `vn.techcare.ui.TechCareFrame` dùng `CardLayout` ở tầng gốc để chuyển mượt giữa chế độ **Khách vãng lai** và **Đã đăng nhập**, kết hợp `JTabbedPane` tự động sinh tab theo đúng phân quyền `Role` (`CUSTOMER`, `STAFF`, `ADMIN`).
   - Chỉ sử dụng `JDialog` dạng modal cho thao tác tạo mới ngắn gọn (tạo lịch đặt mới, Admin tạo tài khoản mới) và `JOptionPane` xác nhận trước các thao tác nhạy cảm (hủy lịch, từ chối yêu cầu, hủy phiếu, đăng xuất).

2. **Bố cục Master–Detail (`JSplitPane`) & Ô nhập thời gian 5 ô:**
   - Mọi màn hình quản lý danh sách (`Đặt và theo dõi lịch`, `Tiếp nhận lịch hẹn`, `Đơn đã nhận`, `Phiếu sửa chữa`, `Dịch vụ`, `Tài khoản`) đều chia 2 vùng:
     - **Bên trái (Master):** `JTable` kết hợp `AbstractTableModel` kiểu tĩnh (type-safe), tự động định dạng tiền tệ VND (`250.000 ₫`, hoặc `"Liên hệ"` khi giá dịch vụ bằng `0`), ngày giờ Việt Nam (`dd/MM/yyyy HH:mm`) và nhãn tiếng Việt từ `Enum.label()`.
   - Ô nhập thời gian hẹn (`DateTimeInputPanel`) dùng 5 ô số tách biệt `dd / MM / yyyy | HH : mm` (24h), tự động nhảy ô và kiểm tra ngày lịch hợp lệ.
   - Menu chọn dịch vụ (`ServiceSelectPanel`) hiển thị gọn 1 dòng và xổ xuống danh sách `[Tên dịch vụ] [Giá] [Tickbox]` cho phép tick chọn nhiều dịch vụ cùng lúc; sau khi chọn vẫn giữ menu mở, in đậm chữ và tô màu nền dòng được chọn.
     - **Bên phải (Detail / Action):** Chi tiết bản ghi và các biểu mẫu thao tác ngữ cảnh.

3. **Hiển thị theo ngữ cảnh trạng thái (Progressive Disclosure):**
   - Trong `StaffRepairOrdersPanel`, các bước xử lý phiếu sửa chữa tự động ẩn/hiện dựa trên trạng thái thực tế của `RepairOrder`:
     - `CONFIRMED` + chưa duyệt giá -> Hiện khung **Chẩn đoán & Gửi báo giá**.
     - `CONFIRMED` + `APPROVED` -> Hiện khung **Bắt đầu sửa chữa** (chỉ bật nút khi đã phân công kỹ thuật viên phụ trách).
     - `IN_PROGRESS` -> Hiện khung **Chi phí cuối & Thanh toán**; chỉ bật nút **Hoàn tất phiếu** sau khi đã ghi nhận thanh toán `PAID`.
     - `COMPLETED` / `CANCELLED` -> Tự động khóa toàn bộ biểu mẫu chỉnh sửa, chỉ hiển thị thông tin tra cứu và lịch sử.

4. **Tách biệt Giao diện và Nghiệp vụ (`TechCareFacade`):**
   - Các Panel Swing **không** gọi trực tiếp `Repository` hay viết truy vấn SQL.
   - Mọi thao tác đọc/ghi đi qua `vn.techcare.ui.TechCareFacade`:
     - Tự động kiểm tra các ràng buộc `@NotBlank`, `@Email`, `@Size`, `@Future`, `@Digits` bằng `jakarta.validation.Validator` trước khi gọi xuống tầng `@Service`.
     - Gom dữ liệu tên Khách hàng, Thiết bị, Dịch vụ, Kỹ thuật viên theo lô (`findAllById`) giúp giao diện hiển thị tên thật rõ ràng thay vì mã số `#id` thô và tránh lỗi N+1 truy vấn.

---

## 2. Sơ đồ phân lớp gói `vn.techcare.ui`

| Tệp nguồn | Vai trò trong giao diện |
| :--- | :--- |
| `TechCareApplication.java` | Khởi chạy Spring Context ở chế độ `WebApplicationType.NONE`, cài đặt giao diện hệ điều hành và mở `TechCareFrame` trên luồng `EventQueue` (EDT). |
| `ui/UiKit.java` | Bộ hằng số màu sắc, phông chữ `Segoe UI`, hàm tạo nút bấm (`BasicButtonUI`), bảng dữ liệu (`JTable`), khung thẻ (`card`), định dạng tiền VND và ngày giờ. |
| `ui/TechCareFacade.java` | Cổng giao tiếp giữa Swing UI và các `@Service` nghiệp vụ; thực thi Bean Validation và ghép nối dữ liệu hiển thị (`View Record`). |
| `ui/Refreshable.java` | Giao diện chung để `TechCareFrame` tự động tải lại dữ liệu mới nhất mỗi khi người dùng chuyển tab hoặc bấm **Làm mới dữ liệu**. |
| `ui/TechCareFrame.java` | Cửa sổ chính (`JFrame`), quản lý phiên người dùng đang đăng nhập (`currentUser`), thanh tiêu đề và các tab chức năng theo `Role`. |
| `ui/GuestAuthPanel.java` | Màn hình Đăng nhập và Đăng ký tài khoản `CUSTOMER` (chuyển đổi bằng `CardLayout`). |
| `ui/CatalogPanel.java` | Bảng tra cứu danh mục dịch vụ dùng chung cho cả Khách vãng lai và Khách hàng đã đăng nhập. |
| `ui/ServiceSelectPanel.java` | Menu chọn nhiều dịch vụ dạng popup 1 dòng gọn `[Tên dịch vụ] [Giá] [Tickbox]`, giữ mở khi tick, in đậm chữ và đổi màu nền dòng đã chọn. |
| `ui/DateTimeInputPanel.java` | Bộ 5 ô nhập thời gian `dd/MM/yyyy | HH:mm` (chuẩn 24h) có lọc chỉ số, tự nhảy ô và kiểm tra ngày lịch. |
| `ui/CustomerBookingsPanel.java` | Màn hình gộp **Đặt và theo dõi lịch**: nhập thông tin máy + chọn dịch vụ tick-box + thời gian 5 ô + tình trạng lỗi, sửa/xóa đơn khi còn `PENDING`, duyệt/từ chối báo giá. |
| `ui/ProfilePanel.java` | Xem thông tin tài khoản, cập nhật Họ tên / Số điện thoại và Đổi mật khẩu đăng nhập. |
| `ui/StaffWorkspacePanel.java` | Tab **Tiếp nhận và quản lý đơn**, gồm 2 tab con **(1.1) Tiếp nhận lịch hẹn** (kèm badge số đơn chưa nhận) và **(1.2) Đơn đã nhận**. |
| `ui/StaffBookingsPanel.java` | **(1.1) Tiếp nhận lịch hẹn**: giữ lịch sử 5 cột `[Mã số đơn, Thiết bị, Dịch vụ, Thời gian hẹn, Kỹ thuật viên]`; khóa nhận lại kèm thông báo `"Đơn này đã được <tên nhân viên> nhận"`. |
| `ui/StaffRepairOrdersPanel.java` | **(1.2) Đơn đã nhận**: chỉ hiển thị đơn của chính người nhận; sau khi nhận mới hiện báo giá, mô tả phương thức sửa chữa, phản hồi khách và thanh toán. |
| `ui/AdminOrdersPanel.java` | Tab **Phiếu sửa chữa** trong Quản trị hệ thống: chỉ Admin xem, lọc, chỉnh sửa toàn bộ thông tin và xóa đơn. |
| `ui/AdminPanel.java` | Khu vực **Quản trị hệ thống** (tab mặc định cho Admin) gồm 4 tab con: Tổng quan KPI, Phiếu sửa chữa, Quản lý dịch vụ (hỗ trợ `"Liên hệ"`), Quản lý tài khoản. |

---

## 3. Cách mở rộng thêm màn hình mới trong NetBeans / IntelliJ

Khi nhóm muốn thêm một chức năng mới (ví dụ: *Thống kê doanh thu theo tháng*):
1. Viết phương thức tính toán dữ liệu trong tầng `@Service` và mở hàm gọi qua `TechCareFacade`.
2. Tạo lớp Panel mới kế thừa `JPanel` và `implements Refreshable`, dùng các hàm dựng sẵn trong `UiKit` (`UiKit.card(...)`, `UiKit.styledTable(...)`, `UiKit.primaryButton(...)`).
3. Đăng ký tab mới vào phương thức `rebuildTabsForRole(Role role)` trong `TechCareFrame.java`.

---

## 4. Script khởi tạo Schema & Dữ liệu mẫu MySQL

Do ứng dụng đặt `spring.jpa.hibernate.ddl-auto=validate` để bảo vệ dữ liệu, nếu chạy trên máy mới chưa có database `techcare`, hãy chạy script dưới đây trong **MySQL Workbench**:

```sql
CREATE DATABASE IF NOT EXISTS techcare
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE techcare;

CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(254) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  phone VARCHAR(30) NULL,
  role VARCHAR(20) NOT NULL,
  active BIT(1) NOT NULL DEFAULT b'1',
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS services (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL UNIQUE,
  description TEXT NULL,
  base_price DECIMAL(12,0) NOT NULL,
  active BIT(1) NOT NULL DEFAULT b'1'
);

CREATE TABLE IF NOT EXISTS devices (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  device_name VARCHAR(100) NOT NULL,
  model VARCHAR(120) NULL,
  serial_number VARCHAR(120) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_devices_customer FOREIGN KEY (customer_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customer_id BIGINT NOT NULL,
  device_id BIGINT NOT NULL,
  service_id BIGINT NOT NULL,
  requested_at DATETIME(6) NOT NULL,
  fault_description TEXT NOT NULL,
  status VARCHAR(20) NOT NULL,
  decision_note VARCHAR(1000) NULL,
  decided_by BIGINT NULL,
  decided_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES users(id),
  CONSTRAINT fk_bookings_device FOREIGN KEY (device_id) REFERENCES devices(id),
  CONSTRAINT fk_bookings_service FOREIGN KEY (service_id) REFERENCES services(id),
  CONSTRAINT fk_bookings_decided_by FOREIGN KEY (decided_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS repair_orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id BIGINT NOT NULL UNIQUE,
  technician_id BIGINT NULL,
  diagnosis TEXT NULL,
  repair_note TEXT NULL,
  estimated_cost DECIMAL(12,0) NULL,
  final_cost DECIMAL(12,0) NULL,
  status VARCHAR(20) NOT NULL,
  quote_status VARCHAR(20) NULL,
  quote_decided_at DATETIME(6) NULL,
  quote_decided_by BIGINT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_orders_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
  CONSTRAINT fk_orders_technician FOREIGN KEY (technician_id) REFERENCES users(id),
  CONSTRAINT fk_orders_quote_decided_by FOREIGN KEY (quote_decided_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS order_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  repair_order_id BIGINT NOT NULL,
  changed_by BIGINT NOT NULL,
  old_status VARCHAR(20) NULL,
  new_status VARCHAR(20) NOT NULL,
  note VARCHAR(1000) NULL,
  created_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_history_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id),
  CONSTRAINT fk_history_actor FOREIGN KEY (changed_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS payments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  repair_order_id BIGINT NOT NULL UNIQUE,
  amount DECIMAL(12,0) NOT NULL,
  method VARCHAR(30) NOT NULL,
  status VARCHAR(20) NOT NULL,
  paid_at DATETIME(6) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  CONSTRAINT fk_payments_order FOREIGN KEY (repair_order_id) REFERENCES repair_orders(id)
);

-- Dữ liệu dịch vụ mẫu (chạy lặp lại an toàn)
INSERT IGNORE INTO services (name, description, base_price, active) VALUES
  ('Vệ sinh laptop & tra keo tản nhiệt', 'Làm sạch bụi quạt, khe tản nhiệt và thay keo tản nhiệt tiêu chuẩn.', 150000, b'1'),
  ('Cài đặt hệ điều hành & tối ưu máy', 'Cài đặt hệ điều hành bản quyền khách cung cấp, driver đầy đủ và kiểm tra ổ cứng.', 200000, b'1'),
  ('Kiểm tra & sửa lỗi nguồn / mainboard', 'Chẩn đoán chuyên sâu lỗi không lên nguồn, sập nguồn đột ngột; báo giá chi tiết trước khi sửa.', 300000, b'1'),
  ('Nâng cấp RAM / SSD', 'Tư vấn tương thích phần cứng, lắp đặt và chuyển dữ liệu sang ổ mới.', 100000, b'1');
```
