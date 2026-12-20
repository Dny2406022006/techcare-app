# TechCare — Ứng dụng Desktop Quản lý Sửa chữa Máy tính (JavaFX, FXML & CSS)

Ứng dụng Desktop xây dựng cho học phần **Công Nghệ Java**, sử dụng **JavaFX 25 (FXML + CSS)** cho toàn bộ giao diện người dùng kết hợp nền tảng nghiệp vụ **Spring Boot 3.5 + Spring Data JPA + MySQL**, không sử dụng web server hay JavaScript.

---

## 1. Công nghệ & Kiến trúc

- **Ngôn ngữ & Runtime:** Java (`JDK 25`, có thể đổi `<java.version>` về `21` trong `pom.xml` nếu máy phòng lab dùng bản cũ hơn).
- **Giao diện (UI/UX):** **JavaFX 25 (`javafx-controls`, `javafx-fxml`) + CSS**, gồm **13 tệp `.fxml`** (tương thích **JavaFX Scene Builder**), **1 tệp stylesheet** [`src/main/resources/css/techcare.css`](src/main/resources/css/techcare.css) và các Controller trong gói `vn.techcare.ui`.
- **Tầng Nghiệp vụ & Dữ liệu:** Spring Boot 3.5.16 (`web-application-type=none`), Spring Data JPA (`ddl-auto=validate`), Jakarta Bean Validation, `spring-security-crypto` (`BCryptPasswordEncoder`), MySQL Connector/J.
- **Tài liệu chi tiết kiến trúc UI/UX & SQL Schema:** xem tại [docs/UI_UX_JAVAFX.md](docs/UI_UX_JAVAFX.md).

### Các chức năng chính theo vai trò
1. **Khách vãng lai (Chưa đăng nhập):**
   - Xem danh mục dịch vụ đang hoạt động và chi tiết bảng giá tham khảo.
   - Đăng ký tài khoản `CUSTOMER` mới; đăng nhập bằng Email + Mật khẩu (mã hóa BCrypt).
2. **Khách hàng (`CUSTOMER`):**
   - Thao tác gộp gọn trong một màn hình **Đặt và theo dõi lịch**: nhập trực tiếp thông tin máy (Tên máy, Model, Serial), chọn **một hoặc nhiều dịch vụ cùng lúc** qua menu xổ xuống gọn `[Tên dịch vụ] [Giá] [Tickbox]`, điền thời gian hẹn qua 5 ô `ngày/tháng/năm | giờ:phút` (24h, múi giờ Việt Nam `Asia/Ho_Chi_Minh`) và mô tả sơ qua tình trạng.
   - Cho phép **chỉnh sửa thông tin vừa nhập** hoặc **xóa đơn** khi yêu cầu chưa được duyệt (`PENDING`).
   - Theo dõi tiến độ sửa chữa, lịch sử xử lý và **Đồng ý / Từ chối báo giá** của kỹ thuật viên.
   - Cập nhật thông tin hồ sơ cá nhân và tự đổi mật khẩu đăng nhập.
3. **Nhân viên kỹ thuật (`STAFF`) & Quản trị viên (`ADMIN`) — Tab `Tiếp nhận và quản lý đơn`:**
   - **(1.1) Tiếp nhận lịch hẹn:** giữ nguyên danh sách lịch sử đơn gồm 5 cột (`Mã số đơn`, `Thiết bị`, `Dịch vụ`, `Thời gian hẹn`, `Kỹ thuật viên`) cùng thông báo số đơn mới chưa ai nhận. Khi có nhân viên nhận thì cột `Kỹ thuật viên` hiện tên người nhận và các nhân viên khác sẽ thấy thông báo `"Đơn này đã được <tên nhân viên> nhận"` (không thể nhận lại). Nhân viên chỉ có nút **Nhận đơn** (Admin có thêm Từ chối kèm lý do cho đơn chưa nhận).
   - **(1.2) Đơn đã nhận:** chỉ hiển thị các đơn mà chính tài khoản đang đăng nhập đã nhận; sau khi nhận đơn mới hiện phần nhập chẩn đoán/báo giá, mô tả phương thức sửa chữa, xem phản hồi của khách hàng, cập nhật tiến độ và thanh toán.
4. **Quản trị viên (`ADMIN`) — Dashboard mặc định `Quản trị hệ thống`:**
   - Khi đăng nhập bằng `ADMIN`, màn hình mở mặc định ở **Tổng quan hệ thống** (tổng tài khoản, dịch vụ hoạt động, đơn mới chờ nhận, phiếu đang sửa, tổng doanh thu đã thu).
   - **Phiếu sửa chữa:** chỉ Admin mới xem, lọc, chỉnh sửa hoặc xóa toàn bộ thông tin của tất cả các đơn/phiếu trong hệ thống.
   - **Quản lý dịch vụ:** thêm mới, cập nhật giá (hỗ trợ đặt `"Liên hệ"`), Ngừng hiển thị / Hiển thị lại.
   - **Quản lý tài khoản:** tạo tài khoản `STAFF` / `CUSTOMER`, đổi vai trò, khóa/mở khóa tài khoản.

---

## 2. Chuẩn bị Cơ sở dữ liệu MySQL

Không dùng tài khoản `root` cho ứng dụng. Mở **MySQL Workbench**:

1. Tạo database `techcare` và bảng dữ liệu bằng script SQL trong mục **4** của tệp [docs/UI_UX_JAVAFX.md](docs/UI_UX_JAVAFX.md) (nếu máy chưa khởi tạo bảng).
2. Vào **Administration → Users and Privileges → Add Account** và tạo tài khoản:
   - **Login Name:** `techcare_app`
   - **Limit to Hosts Matching:** `localhost`
   - **Schema Privileges** trên schema `techcare`: cấp quyền `SELECT`, `INSERT`, `UPDATE`, `DELETE`.

---

## 3. Hướng dẫn mở và chạy trên NetBeans / IntelliJ / Maven

### Cấu hình mật khẩu Database (không lưu mật khẩu vào Git)
Chọn **một trong hai** cách sau trước khi chạy:
1. **Tạo tệp `application-local.properties`** ở thư mục gốc `techcare-app` (tệp này đã được `.gitignore` loại trừ khỏi Git):
   ```properties
   DB_PASSWORD=<mật-khẩu-của-bạn>
   ```
2. **Hoặc đặt biến môi trường** hệ thống / trong Run Configuration của IDE:
   ```text
   DB_URL=jdbc:mysql://localhost:3306/techcare?serverTimezone=UTC&characterEncoding=UTF-8
   DB_USERNAME=techcare_app
   DB_PASSWORD=<mật-khẩu-của-bạn>
   ```

### Cách 1: Chạy trên Apache NetBeans
1. Mở **Apache NetBeans** → chọn **File → Open Project...** → trỏ tới thư mục `techcare-app` (NetBeans tự nhận diện dự án Maven qua `pom.xml`).
2. Chuột phải vào project **TechCare** → chọn **Clean and Build**.
3. Chuột phải vào project → chọn **Run** (lớp khởi chạy chính là `vn.techcare.TechCareApplication`). Cửa sổ Desktop **TechCare** sẽ mở lên.
   - *Lưu ý:* Nếu máy phòng thực hành dùng JDK 21 thay vì JDK 25, chỉ cần đổi `<java.version>25</java.version>` thành `<java.version>21</java.version>` trong `pom.xml`.

### Cách 2: Chạy trên IntelliJ IDEA
1. Mở thư mục `techcare-app` bằng IntelliJ IDEA, đợi Maven tải xong thư viện.
2. Mở tệp `src/main/java/vn/techcare/TechCareApplication.java` và bấm nút **Run**.

### Cách 3: Chạy bằng dòng lệnh Maven
```powershell
mvn javafx:run
```
*(hoặc `mvn spring-boot:run`)*

---

## 4. Khởi tạo tài khoản Quản trị viên (`ADMIN`) đầu tiên

Đăng ký công khai trên giao diện chỉ tạo tài khoản `CUSTOMER`. Để cấp quyền `ADMIN` đầu tiên:

1. Mở ứng dụng TechCare → bấm **Đăng ký** → tạo một tài khoản mới.
2. Trong **MySQL Workbench** (dùng tài khoản quản trị DB), chạy câu lệnh:
   ```sql
   UPDATE techcare.users SET role = 'ADMIN' WHERE email = 'email-vua-dang-ky@example.com';
   ```
3. Quay lại ứng dụng TechCare, **Đăng xuất** rồi **Đăng nhập** lại. Tab **Quản trị hệ thống** sẽ xuất hiện để tạo các tài khoản `STAFF` và danh mục dịch vụ.
