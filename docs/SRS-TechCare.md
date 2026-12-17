# TechCare — Đặc tả yêu cầu phần mềm (SRS)

**Phiên bản:** 1.0 · **Ngày:** 13/11/2026 · **Trạng thái:** Chờ nhóm rà soát

> Tài liệu này là đề xuất hợp đồng triển khai cho MVP sinh viên gồm 5 thành viên. Mục **[QUYẾT ĐỊNH]** hoặc **[GIẢ ĐỊNH]** cần nhóm xác nhận; không được xem là yêu cầu đã chốt.

## 1. Mục đích và phạm vi

### 1.1 Mục đích
Thống nhất yêu cầu có thể kiểm chứng cho TechCare, ứng dụng web quản lý trung tâm sửa chữa máy tính bằng Java. SRS giúp 5 thành viên triển khai các module tương thích và tích hợp được.

### 1.2 Trong phạm vi
Danh mục dịch vụ công khai; khách hàng đăng ký/đăng nhập, hồ sơ và thiết bị; yêu cầu đặt lịch sửa chữa; nhân viên tiếp nhận, phân công, chẩn đoán, báo giá và cập nhật sửa chữa; khách theo dõi order; ghi nhận thanh toán thủ công; ADMIN quản lý cơ bản và xem tổng quan; validation, phân quyền, setup và demo.

### 1.3 Ngoài phạm vi
Cổng thanh toán, kho linh kiện, nhiều chi nhánh, thông báo tự động, tải ảnh, hóa đơn PDF, bảng phân tích chuyên sâu, ứng dụng di động, REST API cho client riêng, tối ưu lịch/điều phối.

### 1.4 Công nghệ nền tảng
Java 25 LTS; Spring Boot 3.x, Spring MVC, Spring Data JPA/Hibernate, Spring Security, Thymeleaf, HTML/CSS, Bootstrap 5, MySQL, Maven, Git/GitHub. Nếu repository đã có phiên bản/quy ước, giữ nguyên; không nâng thư viện hoặc tách dịch vụ nếu chưa có nhu cầu cụ thể.

### 1.5 Thuật ngữ
| Thuật ngữ | Ý nghĩa |
|---|---|
| Booking | Yêu cầu lịch/tiếp nhận của khách; có thể chưa có repair order cho tới khi nhân viên nhận. |
| Repair order | Hồ sơ công việc sửa chữa được tạo cho booking đã tiếp nhận. |
| Staff | Tài khoản nghiệp vụ; MVP gộp nhân viên quầy và kỹ thuật viên. |
| Thời gian mong muốn | Thời điểm khách đề xuất, chưa phải khung giờ được bảo đảm. |
| Thanh toán thủ công | Nhân viên ghi nhận thanh toán ngoài hệ thống; không gọi cổng thanh toán. |
| MVP | Sản phẩm môn học nhỏ, có thể demo; không phải nền tảng sản xuất. |

## 2. Tổng quan hệ thống, tác nhân và giả định

TechCare là một ứng dụng Spring Boot MVC, giao diện Thymeleaf render phía máy chủ, lưu dữ liệu MySQL. Controller xử lý HTTP/form/view; service nắm luật nghiệp vụ, kiểm tra quyền sở hữu, transaction và chuyển trạng thái; repository lưu trữ; entity ánh xạ bảng. Chỉ dùng form/DTO khi bind trực tiếp entity gây lộ dữ liệu hoặc ghép chặt. Phân quyền được kiểm tra phía máy chủ.

| Tác nhân | Mục tiêu/quyền |
|---|---|
| Khách vãng lai | Xem dịch vụ đang hoạt động; đăng ký; đăng nhập. |
| `CUSTOMER` | Quản lý hồ sơ/thiết bị của mình; gửi và xem booking/order của mình; hủy khi đủ điều kiện; đánh giá tùy chọn. |
| `STAFF` | Xử lý yêu cầu; phân công kỹ thuật viên; ghi chẩn đoán, báo giá, ghi chú, trạng thái, chi phí cuối và thanh toán thủ công. |
| `ADMIN` | Quản lý người dùng/vai trò, dịch vụ, mọi booking/order/phân công và tổng quan cơ bản; có thể làm nghiệp vụ STAFF. |

**[GIẢ ĐỊNH]** STAFF bao gồm kỹ thuật viên; người được phân công là tài khoản STAFF. Đăng ký công khai luôn tạo CUSTOMER; tài khoản STAFF/ADMIN được ADMIN cấp hoặc khởi tạo bằng dữ liệu mẫu. **[QĐ D-02]** Chỉ tách STAFF thành lễ tân/kỹ thuật viên nếu môn học yêu cầu.

## 3. Sơ đồ Use Case

```mermaid
flowchart LR
  Visitor([Khách vãng lai]) --> UC1((Xem dịch vụ))
  Visitor --> UC2((Đăng ký / đăng nhập))
  Customer([CUSTOMER]) --> UC3((Quản lý hồ sơ và thiết bị))
  Customer --> UC4((Tạo booking))
  Customer --> UC5((Xem booking và theo dõi))
  Customer --> UC6((Hủy booking đủ điều kiện))
  Customer --> UC7((Đánh giá order hoàn tất - tùy chọn))
  Staff([STAFF]) --> UC8((Xem và quyết định tiếp nhận))
  Staff --> UC9((Phân công / chẩn đoán / báo giá))
  Staff --> UC10((Cập nhật trạng thái sửa chữa))
  Staff --> UC11((Ghi chi phí cuối và thanh toán))
  Admin([ADMIN]) --> UC12((Quản lý dịch vụ))
  Admin --> UC13((Quản lý tài khoản và vai trò))
  Admin --> UC14((Xem tổng quan vận hành))
  Admin --> UC8
  Admin --> UC9
  Admin --> UC10
  Admin --> UC11
```

**[QĐ D-03]** Sơ đồ gộp đăng ký và đăng nhập để gọn; triển khai nên có màn hình riêng. Review là tùy chọn, không chặn phát hành MVP nếu nhóm không chọn.

## 4. Yêu cầu chức năng

| ID | Yêu cầu | Ưu tiên |
|---|---|---|
| FR-01 | Hiển thị dịch vụ đang hoạt động, mô tả và giá cơ bản cho khách vãng lai/người dùng đã đăng nhập. | Bắt buộc |
| FR-02 | Đăng ký CUSTOMER bằng email duy nhất và mật khẩu mã hóa; xác thực người dùng và kết thúc phiên bằng đăng xuất. | Bắt buộc |
| FR-03 | Cho phép người dùng đã đăng nhập xem/cập nhật hồ sơ cơ bản của chính mình. | Bắt buộc |
| FR-04 | Cho CUSTOMER tạo/xem/cập nhật khi được phép/xóa thiết bị của mình; chặn dùng thiết bị người khác. | Bắt buộc |
| FR-05 | CUSTOMER gửi booking với thiết bị của mình, dịch vụ đang hoạt động, thời gian mong muốn và mô tả lỗi. Booking mới có `PENDING`. | Bắt buộc |
| FR-06 | CUSTOMER chỉ xem danh sách/chi tiết booking, order, trạng thái/lịch sử của mình và chi phí/thanh toán cuối khi có. | Bắt buộc |
| FR-07 | CUSTOMER chỉ hủy trong trạng thái/cửa sổ được cho phép; lưu việc hủy và lý do nếu quy tắc yêu cầu. **[QĐ D-04]** chốt thời hạn/lý do. | Bắt buộc |
| FR-08 | STAFF/ADMIN tiếp nhận hoặc từ chối booking PENDING; tiếp nhận tạo tối đa một repair order; từ chối/hủy cần lý do. | Bắt buộc |
| FR-09 | STAFF/ADMIN phân công kỹ thuật viên hợp lệ và ghi chẩn đoán, chi phí ước tính, ghi chú sửa chữa. | Bắt buộc |
| FR-10 | STAFF/ADMIN chỉ chuyển repair status theo luồng hợp lệ; mỗi lần chuyển tạo order_history gồm người thao tác/thời gian/ghi chú. | Bắt buộc |
| FR-11 | STAFF/ADMIN ghi chi phí cuối và một payment thủ công cho mỗi order, gồm số tiền/phương thức/trạng thái. | Bắt buộc |
| FR-12 | ADMIN tạo/cập nhật/vô hiệu hóa tài khoản/vai trò; không cho đăng ký công khai hoặc CUSTOMER tăng quyền. | Bắt buộc |
| FR-13 | ADMIN tạo/cập nhật/vô hiệu hóa dịch vụ và xem tổng quan số lượng/doanh thu đã ghi nhận. | Bắt buộc |
| FR-14 | Tùy chọn: CUSTOMER sở hữu order hoàn tất gửi tối đa một rating/comment. | Tùy chọn |
| FR-15 | Kiểm tra dữ liệu form phía máy chủ; hiển thị lỗi hữu ích, không nhạy cảm và giữ dữ liệu an toàn đã nhập. | Bắt buộc |
| FR-16 | Cung cấp hướng dẫn build, cấu hình DB, dữ liệu mẫu và demo cục bộ có thể lặp lại. | Bắt buộc |

## 5. Mô tả Use Case chi tiết

### UC-01 — Xem dịch vụ (FR-01)
**Tác nhân chính:** Khách vãng lai. **Tiền điều kiện:** Danh mục dịch vụ truy cập được. **Kích hoạt:** Mở danh sách/chi tiết dịch vụ.
**Luồng chính:** 1) Hệ thống liệt kê dịch vụ đang hoạt động. 2) Khách mở một dịch vụ. 3) Hệ thống hiển thị mô tả và giá cơ bản.
**Ngoại lệ:** Không có dịch vụ đang hoạt động → hiện trạng thái trống. URL dịch vụ không tồn tại/đã tắt → not found.
**Hậu điều kiện:** Không đổi dữ liệu.

### UC-02 — Đăng ký, đăng nhập, đăng xuất (FR-02, FR-12)
**Tác nhân:** Khách vãng lai/người dùng. **Tiền điều kiện:** Email đăng ký chưa dùng; đăng nhập yêu cầu tài khoản hoạt động. **Kích hoạt:** Gửi form hoặc chọn đăng xuất.
**Luồng chính (đăng ký):** 1) Nhập tên, email, mật khẩu, điện thoại tùy chọn. 2) Server kiểm tra. 3) Lưu CUSTOMER với mật khẩu đã mã hóa và mặc định an toàn. 4) Hiện xác nhận/trang đăng nhập.
**Luồng chính (đăng nhập/đăng xuất):** 1) Gửi thông tin đăng nhập. 2) Security xác thực và tạo phiên. 3) Đăng xuất hủy phiên.
**Ngoại lệ:** Email trùng/sai hoặc input không hợp lệ → lỗi tại trường; sai credential/tài khoản khóa → lỗi chung, không tiết lộ email có tồn tại không. Không có lựa chọn role công khai.
**Hậu điều kiện:** CUSTOMER mới được tạo hoặc phiên được bắt đầu/kết thúc.

### UC-03 — Quản lý hồ sơ và thiết bị (FR-03, FR-04)
**Tác nhân:** CUSTOMER. **Tiền điều kiện:** Đã đăng nhập. **Kích hoạt:** Mở quản lý hồ sơ/thiết bị.
**Luồng chính:** 1) Hệ thống chỉ tải dữ liệu người hiện tại. 2) Người dùng thêm/sửa/xóa hồ sơ hoặc thiết bị của mình. 3) Server kiểm tra và lưu.
**Ngoại lệ:** ID của người khác/thiết bị người khác → từ chối hoặc not found; xóa thiết bị đã được booking tham chiếu có thể phá lịch sử (**[QĐ D-05]** từ chối hay soft delete); input sai → báo lỗi.
**Hậu điều kiện:** Thay đổi hợp lệ của người dùng được lưu.

### UC-04 — Tạo booking (FR-05)
**Tác nhân:** CUSTOMER. **Tiền điều kiện:** Đăng nhập; thiết bị thuộc khách; dịch vụ đang hoạt động. **Kích hoạt:** Gửi form yêu cầu.
**Luồng chính:** 1) Chọn thiết bị và dịch vụ. 2) Nhập thời gian mong muốn/mô tả lỗi. 3) Server kiểm tra và tạo booking PENDING. 4) Hiện xác nhận/mã booking.
**Ngoại lệ:** Thời gian quá khứ, thiếu/sai trường, dịch vụ đã tắt hoặc thiết bị người khác → từ chối và báo an toàn. MVP không kiểm tra trùng khung giờ (**[GIẢ ĐỊNH]** thời gian đề xuất không giữ chỗ).
**Hậu điều kiện:** Có một booking PENDING, chủ sở hữu và nhân viên thấy được.

### UC-05 — Xem booking, order và tiến độ (FR-06)
**Tác nhân:** CUSTOMER. **Tiền điều kiện:** Đã đăng nhập. **Kích hoạt:** Mở danh sách/chi tiết.
**Luồng chính:** 1) Query được giới hạn theo customer hiện tại. 2) Khách chọn mục. 3) Hệ thống hiển thị booking, order nếu có, trạng thái/lịch sử, chi phí/thanh toán cuối khi có.
**Ngoại lệ:** ID của người khác → từ chối/not found, không tiết lộ dữ liệu; chưa có order → chỉ hiện trạng thái booking.
**Hậu điều kiện:** Không đổi dữ liệu.

### UC-06 — Hủy booking (FR-07)
**Tác nhân:** CUSTOMER. **Tiền điều kiện:** Booking của chính mình và đang đủ điều kiện. **Kích hoạt:** Gửi yêu cầu hủy.
**Luồng chính:** 1) Hệ thống kiểm tra chủ sở hữu/điều kiện. 2) Khách xác nhận (nhập lý do nếu được chọn). 3) Đặt CANCELLED và ghi người/thời gian/ghi chú vào lịch sử phù hợp.
**Ngoại lệ:** Không đủ điều kiện/booking người khác → từ chối; hủy lặp lại → trả kết quả idempotent hoặc lỗi validation (**[QĐ D-04]**).
**Hậu điều kiện:** Trạng thái booking/order và lịch sử thể hiện việc hủy.

### UC-07 — Xem xét tiếp nhận; xác nhận hoặc từ chối (FR-08)
**Tác nhân:** STAFF/ADMIN. **Tiền điều kiện:** Đăng nhập đúng quyền; booking PENDING. **Kích hoạt:** Mở hàng đợi và chọn quyết định.
**Luồng chính (nhận):** 1) Xem booking/thiết bị/dịch vụ/lỗi. 2) Xác nhận. 3) Trong một transaction đổi booking thành CONFIRMED, tạo repair order ban đầu CONFIRMED, có thể gán kỹ thuật viên và ghi lịch sử đầu tiên. 4) Báo thành công.
**Ngoại lệ:** Từ chối → cần lý do, đặt booking CANCELLED (không có status DECLINED riêng trong schema đề xuất); thao tác đồng thời/lặp → unique booking_id chặn order trùng. **[QĐ D-06]** chốt ánh xạ trạng thái và có cần trạng thái từ chối riêng.
**Hậu điều kiện:** Booking có tối đa một order; quyết định/lịch sử được lưu.

### UC-08 — Phân công; chẩn đoán và báo giá (FR-09)
**Tác nhân:** STAFF/ADMIN. **Tiền điều kiện:** Có repair order; người được gán là STAFF đang hoạt động. **Kích hoạt:** Lưu phân công/chẩn đoán/ước tính.
**Luồng chính:** 1) Chọn kỹ thuật viên. 2) Nhập chẩn đoán, chi phí ước tính, ghi chú. 3) Kiểm tra, lưu và hiển thị order.
**Ngoại lệ:** Assignee không hoạt động/không phải STAFF, tiền âm, order không tồn tại → từ chối. Quy trình duyệt báo giá chưa được biểu diễn trong 8 bảng/trạng thái hiện tại (**[QĐ D-07]**).
**Hậu điều kiện:** Phân công, chẩn đoán, ước tính được lưu.

### UC-09 — Cập nhật trạng thái và lịch sử (FR-10)
**Tác nhân:** STAFF/ADMIN. **Tiền điều kiện:** Order tồn tại, người dùng có quyền. **Kích hoạt:** Gửi trạng thái mới và ghi chú.
**Luồng chính:** 1) Service kiểm tra chuyển trạng thái. 2) Trong một transaction lưu status và history gồm actor/trạng thái cũ-mới/ghi chú/thời gian. 3) Tracking của khách hiển thị trạng thái mới.
**Ngoại lệ:** Chuyển trạng thái sai, order kết thúc, thiếu actor/order → từ chối, không cập nhật một phần. **[QĐ D-08]** xác nhận `CONFIRMED` có thể sang `COMPLETED` không.
**Hậu điều kiện:** Order và history nhất quán; lỗi thì cả hai không đổi.

### UC-10 — Ghi chi phí cuối và thanh toán thủ công (FR-11)
**Tác nhân:** STAFF/ADMIN. **Tiền điều kiện:** Order tồn tại. **Kích hoạt:** Lưu charge/kết quả thanh toán.
**Luồng chính:** 1) Nhập chi phí cuối, số tiền, phương thức, trạng thái và thời điểm thanh toán tùy chọn. 2) Kiểm tra chính sách số tiền. 3) Lưu transaction; MVP một payment/order. 4) Khách xem kết quả.
**Ngoại lệ:** Thanh toán trùng, phương thức/trạng thái/số tiền sai → từ chối; chưa chốt unpaid/partial (**[QĐ D-09]**). Lỗi thanh toán không tự động hoàn tất order.
**Hậu điều kiện:** Payment thủ công và chi phí cuối được ghi. Điều kiện thanh toán để hoàn tất còn bỏ ngỏ.

### UC-11 — Quản lý dịch vụ (FR-13)
**Tác nhân:** ADMIN. **Tiền điều kiện:** ADMIN đăng nhập. **Kích hoạt:** Thêm/sửa/vô hiệu hóa dịch vụ.
**Luồng chính:** 1) Nhập tên/mô tả/giá/trạng thái hoạt động. 2) Kiểm tra và lưu. 3) Danh mục chỉ hiển thị dịch vụ hoạt động.
**Ngoại lệ:** Chính sách tên trùng, giá âm/sai → báo lỗi. Vô hiệu hóa giữ tham chiếu lịch sử booking.
**Hậu điều kiện:** Danh mục cập nhật, dữ liệu lịch sử còn nguyên.

### UC-12 — Quản lý tài khoản và vai trò (FR-12)
**Tác nhân:** ADMIN. **Tiền điều kiện:** ADMIN đăng nhập. **Kích hoạt:** Tạo/cập nhật/vô hiệu hóa user/role.
**Luồng chính:** 1) Tìm hoặc tạo tài khoản. 2) Chọn role/trạng thái được phép. 3) Kiểm tra email duy nhất và lưu. 4) Báo kết quả.
**Ngoại lệ:** Email trùng/role sai → từ chối; ngăn hạ quyền/xóa ADMIN đang hoạt động cuối cùng (**[GIẢ ĐỊNH]** biện pháp bảo vệ); không hiển thị password hash.
**Hậu điều kiện:** Quyền truy cập tài khoản phản ánh trạng thái đã chọn.

### UC-13 — Xem tổng quan vận hành (FR-13)
**Tác nhân:** ADMIN. **Tiền điều kiện:** ADMIN đăng nhập. **Kích hoạt:** Mở tổng quan.
**Luồng chính:** Hiển thị số lượng booking/order cơ bản và tổng payment đã ghi nhận cho kỳ/toàn thời gian (**[QĐ D-10]** định nghĩa kỳ).
**Ngoại lệ:** Chưa có dữ liệu → số 0/trạng thái trống; lỗi truy vấn → thông báo an toàn.
**Hậu điều kiện:** Không đổi dữ liệu.

### UC-14 — Gửi đánh giá tùy chọn (FR-14)
**Tác nhân:** CUSTOMER. **Tiền điều kiện:** Đã chọn review; order hoàn tất thuộc khách; chưa review. **Kích hoạt:** Gửi rating/comment.
**Luồng chính:** Kiểm tra rating 1–5 và độ dài nhận xét; lưu tối đa một review/order.
**Ngoại lệ:** Không đủ điều kiện/order người khác/review trùng/rating sai → từ chối. **[QĐ D-11]** chọn triển khai review trong MVP hay bỏ bảng để còn 7 bảng.
**Hậu điều kiện:** Có tối đa một review cho order hoàn tất.

## 6. Quy tắc nghiệp vụ và chuyển trạng thái

1. Mỗi booking thuộc một CUSTOMER, một device và một service; tại thời điểm tạo, device phải thuộc CUSTOMER đó.
2. Booking tạo không hoặc một repair order; `repair_orders.booking_id` có UNIQUE.
3. CUSTOMER chỉ xem/thay đổi hồ sơ, device, booking, order, review của mình. STAFF xem dữ liệu cần cho vận hành; ADMIN xem toàn bộ.
4. Chỉ ADMIN quản lý role và service; signup công khai chỉ cấp CUSTOMER.
5. Tiền dùng `DECIMAL` cố định, không dùng số thực; cần thống nhất đơn vị/scale (**[QĐ D-12]**, đề xuất VND và `DECIMAL(12,0)`).
6. Thay đổi trạng thái và dòng history cùng commit hoặc cùng rollback.
7. Chỉ service active được đặt; tắt service không xóa tham chiếu lịch sử.
8. MVP không có cổng thanh toán, đảm bảo sức chứa lịch, hay quản lý kho.

**Trạng thái đề xuất:** Booking: `PENDING → CONFIRMED` hoặc `CANCELLED`; `CONFIRMED → CANCELLED` nếu chính sách cho phép. Repair: `CONFIRMED → IN_PROGRESS → COMPLETED`; booking bị hủy có thể hủy order liên quan nếu order đã tạo. Luồng tách booking và repair (**[QĐ D-06]**). `CANCELLED`, `COMPLETED` là kết thúc. Mỗi chuyển trạng thái cần actor hợp lệ và history. Chốt quy tắc báo giá, chuyển thẳng sang hoàn tất, hủy và điều kiện thanh toán trước khi code (D-04, D-07, D-08, D-09).

## 7. Ma trận quyền

| Năng lực | Khách | CUSTOMER (của mình) | STAFF | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Xem dịch vụ đang hoạt động | ✓ | ✓ | ✓ | ✓ |
| Đăng ký CUSTOMER/đăng nhập | ✓ | — | — | — |
| Quản lý hồ sơ/thiết bị của mình | — | ✓ | — | — |
| Tạo/xem booking và tracking của mình | — | ✓ | — | — |
| Hủy booking đủ điều kiện | — | ✓ | — | — |
| Gửi review đủ điều kiện (tùy chọn) | — | ✓ | — | — |
| Tiếp nhận/phân công/cập nhật repair | — | — | ✓ | ✓ |
| Ghi chẩn đoán/báo giá/charge/payment | — | — | ✓ | ✓ |
| Quản lý danh mục dịch vụ | — | — | — | ✓ |
| Quản lý tài khoản và role | — | — | — | ✓ |
| Xem toàn bộ dữ liệu/tổng quan | — | — | Phạm vi vận hành | ✓ |

Mọi quyền phải được kiểm tra ở route máy chủ và service kiểm soát quyền sở hữu; ẩn liên kết giao diện không thay thế phân quyền.

## 8. Mô hình dữ liệu và ERD chi tiết

**Đề xuất xử lý quan hệ:** giữ `customer_id` và `device_id` trên booking. `bookings.customer_id` lặp thông tin suy ra từ `devices.customer_id` để truy vấn/kiểm tra quyền thuận tiện; service phải bảo đảm hai giá trị khớp, hoặc dùng composite FK nếu quy ước DB hỗ trợ. `reviews` tùy chọn. Chỉ tạo `repair_orders` khi tiếp nhận. Một payment/order và một review/order là giới hạn MVP, không phải sự thật phổ quát.

```mermaid
erDiagram
  USERS ||--o{ DEVICES : so_huu
  USERS ||--o{ BOOKINGS : tao_yeu_cau
  SERVICES ||--o{ BOOKINGS : duoc_chon
  DEVICES ||--o{ BOOKINGS : duoc_sua
  BOOKINGS ||--o| REPAIR_ORDERS : co_the_tao
  USERS o|--o{ REPAIR_ORDERS : ky_thuat_vien
  REPAIR_ORDERS ||--o{ ORDER_HISTORY : ghi_nhan
  USERS ||--o{ ORDER_HISTORY : thao_tac
  REPAIR_ORDERS ||--o| PAYMENTS : co
  REPAIR_ORDERS ||--o| REVIEWS : co_the_nhan
  USERS ||--o{ REVIEWS : viet
```

Ký hiệu: `PK` khóa chính; `FK` khóa ngoại; `UQ` duy nhất; `NN` không null. Kiểu dữ liệu đề xuất cho MySQL/InnoDB/utf8mb4. `id` là `BIGINT UNSIGNED AUTO_INCREMENT`. Timestamp dùng `DATETIME`; **[QĐ D-13]** thống nhất múi giờ (đề xuất lưu UTC, hiển thị giờ địa phương).

| Bảng.cột | Kiểu | Ràng buộc | Ý nghĩa |
|---|---|---|---|
| `users.id` | BIGINT UNSIGNED | PK, NN, AI | ID tài khoản |
| `users.full_name` | VARCHAR(120) | NN | Tên hiển thị |
| `users.email` | VARCHAR(254) | NN, UQ | Email đăng nhập; chuẩn hóa nhất quán |
| `users.password_hash` | VARCHAR(255) | NN | Mật khẩu đã mã hóa bởi Spring Security |
| `users.phone` | VARCHAR(30) | NULL | Điện thoại tùy chọn |
| `users.role` | VARCHAR(20) | NN | CUSTOMER / STAFF / ADMIN |
| `users.active` | BOOLEAN | NN, mặc định true | Cho phép đăng nhập |
| `users.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật |
| `services.id` | BIGINT UNSIGNED | PK, NN, AI | ID dịch vụ |
| `services.name` | VARCHAR(120) | NN, UQ (đề xuất) | Tên dịch vụ |
| `services.description` | TEXT | NULL | Nội dung công khai |
| `services.base_price` | DECIMAL(12,0) | NN | Đề xuất VND, không âm |
| `services.active` | BOOLEAN | NN, mặc định true | Hiển thị/được phép đặt |
| `services.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật |
| `devices.id` | BIGINT UNSIGNED | PK, NN, AI | ID thiết bị |
| `devices.customer_id` | BIGINT UNSIGNED | FK users.id, NN, index | Chủ thiết bị; phải là CUSTOMER |
| `devices.device_name` | VARCHAR(100) | NN | Tên/loại thiết bị |
| `devices.model` | VARCHAR(120) | NULL | Model |
| `devices.serial_number` | VARCHAR(120) | NULL | Số serial tùy chọn; chính sách unique chưa chốt |
| `devices.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật |
| `bookings.id` | BIGINT UNSIGNED | PK, NN, AI | ID booking |
| `bookings.customer_id` | BIGINT UNSIGNED | FK users.id, NN, index | Khách yêu cầu |
| `bookings.device_id` | BIGINT UNSIGNED | FK devices.id, NN, index | Thiết bị được chọn |
| `bookings.service_id` | BIGINT UNSIGNED | FK services.id, NN, index | Dịch vụ yêu cầu |
| `bookings.requested_at` | DATETIME | NN | Thời gian khách mong muốn |
| `bookings.fault_description` | TEXT | NN | Mô tả sự cố |
| `bookings.status` | VARCHAR(20) | NN, index | PENDING / CONFIRMED / CANCELLED |
| `bookings.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật; updated_at là cột đề xuất thêm |
| `repair_orders.id` | BIGINT UNSIGNED | PK, NN, AI | ID repair order |
| `repair_orders.booking_id` | BIGINT UNSIGNED | FK bookings.id, NN, UQ | Tối đa một order/booking |
| `repair_orders.technician_id` | BIGINT UNSIGNED | FK users.id, NULL, index | STAFF được phân công |
| `repair_orders.diagnosis` | TEXT | NULL | Chẩn đoán |
| `repair_orders.repair_note` | TEXT | NULL | Ghi chú hiện tại/sửa chữa |
| `repair_orders.estimated_cost`, `final_cost` | DECIMAL(12,0) | NULL | Đề xuất VND, không âm |
| `repair_orders.status` | VARCHAR(20) | NN, index | CONFIRMED / IN_PROGRESS / COMPLETED / CANCELLED |
| `repair_orders.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật |
| `order_history.id` | BIGINT UNSIGNED | PK, NN, AI | ID lịch sử |
| `order_history.repair_order_id` | BIGINT UNSIGNED | FK repair_orders.id, NN, index | Order cha |
| `order_history.changed_by` | BIGINT UNSIGNED | FK users.id, NN, index | Người thao tác |
| `order_history.old_status` | VARCHAR(20) | NULL | Trạng thái cũ; sự kiện đầu có thể NULL |
| `order_history.new_status` | VARCHAR(20) | NN | Trạng thái mới |
| `order_history.note` | VARCHAR(1000) | NULL | Ghi chú kiểm toán |
| `order_history.created_at` | DATETIME | NN | Thời điểm sự kiện |
| `payments.id` | BIGINT UNSIGNED | PK, NN, AI | ID payment |
| `payments.repair_order_id` | BIGINT UNSIGNED | FK repair_orders.id, NN, UQ | Một payment/order trong MVP |
| `payments.amount` | DECIMAL(12,0) | NN | Số tiền ghi nhận |
| `payments.method` | VARCHAR(30) | NN | Cash/transfer/loại khác đã thống nhất |
| `payments.status` | VARCHAR(20) | NN | RECORDED / PAID / UNPAID đề xuất; cần chốt |
| `payments.paid_at` | DATETIME | NULL | Thời điểm trả nếu có |
| `payments.created_at`, `updated_at` | DATETIME | NN | Thời điểm tạo/cập nhật |
| `reviews.id` | BIGINT UNSIGNED | PK, NN, AI | ID review, bảng tùy chọn |
| `reviews.repair_order_id` | BIGINT UNSIGNED | FK repair_orders.id, NN, UQ | Tối đa một review/order |
| `reviews.customer_id` | BIGINT UNSIGNED | FK users.id, NN, index | Người viết; phải sở hữu order |
| `reviews.rating` | TINYINT UNSIGNED | NN | 1–5, validation phía ứng dụng/DB |
| `reviews.comment` | VARCHAR(1000) | NULL | Nhận xét tùy chọn |
| `reviews.created_at` | DATETIME | NN | Thời điểm review |

Cardinality: USERS 1:N DEVICES/BOOKINGS; SERVICES 1:N BOOKINGS; DEVICES 1:N BOOKINGS; BOOKINGS 1:0..1 REPAIR_ORDERS; USERS 0..1 người nhận việc:N repair orders; REPAIR_ORDERS 1:N ORDER_HISTORY; USERS 1:N sự kiện history; REPAIR_ORDERS 1:0..1 PAYMENTS và (tùy chọn) REVIEWS; USERS 1:N REVIEWS. Hạn chế xóa dữ liệu đã được history tham chiếu; ưu tiên vô hiệu hóa service/user. **[QĐ D-14]** chốt chính sách xóa FK và cách đảm bảo customer booking khớp chủ thiết bị (service layer hoặc composite FK).

## 9. Kiểm tra dữ liệu, bảo mật và toàn vẹn

- Kiểm tra mọi trường người dùng nhập phía máy chủ: bắt buộc, email/độ dài, chính sách mật khẩu, giới hạn text, thời gian yêu cầu, tiền không âm/dương theo chính sách, enum hợp lệ, rating 1–5.
- Mã hóa password bằng Spring Security `PasswordEncoder`; không lưu/log password thô hoặc secret. Không render `password_hash`.
- Giữ CSRF cho form thay đổi dữ liệu; dùng HTTP method an toàn cho thao tác đọc.
- Kiểm tra quyền role tại route và quyền sở hữu từng bản ghi ở service; ID bị sửa phải bị từ chối mà không làm lộ bản ghi.
- Signup công khai chỉ tạo CUSTOMER. ADMIN kiểm soát role; bảo vệ ADMIN hoạt động cuối cùng (**giả định**).
- Dùng transaction cho tiếp nhận/tạo order/history, cập nhật status/history, payment/completion; DB ràng buộc unique email, booking-order, order-payment, order-review và FK.
- Dùng ORM/truy vấn tham số hóa; giữ cơ chế escape output mặc định của Thymeleaf; không hiển thị stack trace/chi tiết nội bộ.
- Hiển thị lỗi validation theo trường, giữ input an toàn. Log sự kiện vận hành hữu ích nhưng không ghi credential/dữ liệu cá nhân không cần thiết.

## 10. Yêu cầu phi chức năng

| ID | Yêu cầu |
|---|---|
| NFR-01 Dễ sử dụng | Luồng khách/nhân viên chính dễ hiểu trên trình duyệt máy tính; giao diện Bootstrap responsive là đủ cho demo. |
| NFR-02 Hiệu năng | Với dữ liệu demo tối đa 1.000 booking, thao tác danh sách/chi tiết thường dưới 2 giây trên máy nhóm; có thể phân trang khi cần. Đây là mục tiêu, không phải SLA sản xuất. |
| NFR-03 Tin cậy | Thao tác nhiều bảng quan trọng có transaction; validation lỗi không được cập nhật một phần. |
| NFR-04 Bảo mật | Đạt yêu cầu xác thực, role, sở hữu bản ghi, mã hóa credential, CSRF, lỗi an toàn và validation tại Mục 9. |
| NFR-05 Bảo trì | Tuân thủ MVC/service/repository và package hiện tại; không đặt business logic trong controller/template. |
| NFR-06 Tương thích | Chạy với phiên bản Java/MySQL đã thống nhất và lệnh Maven/cấu hình được ghi rõ. |
| NFR-07 Toàn vẹn dữ liệu | Constraint và luật trạng thái ở service giữ tham chiếu và chuyển trạng thái hợp lệ. |
| NFR-08 Demo được | Cài đặt local mới và dữ liệu mẫu có thể minh họa luồng từ đầu tới cuối. |
| NFR-09 Tiếp cận | Form có nhãn, điều khiển dùng được bằng bàn phím, lỗi nhìn thấy và tương phản đủ với component tiêu chuẩn. |

## 11. Tiêu chí nghiệm thu ánh xạ yêu cầu

| ID | Điều kiện kiểm chứng / kết quả mong đợi | Ánh xạ |
|---|---|---|
| AC-01 | Khách mở danh mục; dịch vụ active hiện tên/chi tiết/giá, dịch vụ inactive không đặt được. | FR-01, FR-13 |
| AC-02 | Người mới đăng ký; credential lưu dạng mã hóa; email trùng bị chặn; role công khai không đổi khỏi CUSTOMER. | FR-02, FR-12 |
| AC-03 | CUSTOMER quản lý hồ sơ/thiết bị của mình; sửa ID người khác bị từ chối; input sai có lỗi dễ hiểu. | FR-03, FR-04, FR-15 |
| AC-04 | CUSTOMER chọn thiết bị của mình/dịch vụ active, gửi yêu cầu hợp lệ; booking PENDING hiện ở danh sách mình và hàng đợi staff. | FR-05 |
| AC-05 | Có hai khách; đổi ID booking/order không làm lộ dữ liệu của khách kia. | FR-06, FR-15 |
| AC-06 | Khách hủy booking hợp lệ; trạng thái/history đổi; hủy không hợp lệ bị từ chối. | FR-07, FR-10 |
| AC-07 | Staff nhận booking một lần; chỉ một order được tạo; từ chối có lý do và không sinh order trùng. | FR-08 |
| AC-08 | Staff gán STAFF đang hoạt động, nhập chẩn đoán/ước tính; assignee sai/giá âm bị từ chối. | FR-09, FR-15 |
| AC-09 | Staff chuyển trạng thái hợp lệ; order/history cùng đổi; chuyển sai không đổi dữ liệu. | FR-10 |
| AC-10 | Staff ghi charge và payment thủ công; khách xem đúng kết quả; xử lý payment trùng theo chính sách được duyệt. | FR-11 |
| AC-11 | ADMIN quản lý dịch vụ/tài khoản và xem số liệu/doanh thu đã định nghĩa; STAFF/CUSTOMER không dùng thao tác admin. | FR-12, FR-13 |
| AC-12 | Nếu có review: chỉ chủ order hoàn tất gửi được một rating 1–5. Nếu bỏ, không có UI/bảng review. | FR-14 |
| AC-13 | Setup mới theo README, build/chạy với stack đã thống nhất và demo xong: khách yêu cầu → tiếp nhận → sửa chữa → payment/hoàn tất → tracking. | FR-16, NFR-06, NFR-08 |

## 12. Phân công 5 thành viên, hợp đồng chung và tích hợp

| Thành viên | Module chính | Hợp đồng/sản phẩm |
|---|---|---|
| 1 | User và bảo mật | Đăng ký/đăng nhập/hồ sơ, role, phân quyền route, quản lý tài khoản; thống nhất `User`, `Role`, layout đăng nhập. |
| 2 | Danh mục dịch vụ và thiết bị | Trang dịch vụ/admin, quản lý thiết bị khách; thống nhất `Service`, `Device`, tên form/route. |
| 3 | Booking | Tạo/list booking, quyền sở hữu, giao diện tiếp nhận và kiểm tra lịch nếu có; thống nhất `Booking`/enum trạng thái booking. |
| 4 | Repair | Tạo order, phân công, chẩn đoán/báo giá, chuyển trạng thái/history; sở hữu enum và hợp đồng transition service. |
| 5 | Payment và tích hợp | Payment thủ công, tổng quan cơ bản, hỗ trợ tích hợp, dữ liệu demo/tài liệu; thống nhất enum payment và tổng hợp dashboard. |

Quy ước chung: một nhánh chính và feature branch, commit nhỏ; chốt field schema/entity, enum, URL, tên form và Thymeleaf fragment trước khi code song song. Controller gọi service, không gọi repository trực tiếp; service quản lý transaction và quyền dữ liệu. Tích hợp liên tục; mỗi người review module và cùng hỗ trợ tích hợp (không giao toàn bộ test cho thành viên 5). Thay đổi schema/security contract cần cả nhóm duyệt. Không bắt buộc API/migration framework; theo cấu hình sẵn có.

## 13. Kế hoạch 6 tuần

| Tuần | Kết quả / điều kiện kết thúc |
|---|---|
| 1 — Thống nhất | Duyệt D-01..D-14, quy trình/trạng thái, ma trận quyền, ERD, màn hình, workflow Git. |
| 2 — Nền tảng | App chạy; MySQL kết nối; schema/entity thống nhất; xác thực và layout chạy được. |
| 3 — Luồng khách | Danh mục, thiết bị, tạo/list booking, validation và kiểm tra sở hữu hoạt động. |
| 4 — Vận hành | Intake, tạo order, phân công, chẩn đoán/ước tính, status/history và payment hoạt động. |
| 5 — Tích hợp | Tracking khách, trang admin/tổng quan, quyền và workflow đầy đủ tích hợp; xử lý dữ liệu. |
| 6 — Bàn giao | Sửa lỗi, hướng dẫn setup/demo và dữ liệu mẫu, diễn tập demo/báo cáo. |

Điều chỉnh theo lịch môn; không thêm phạm vi chỉ để lấp mốc.

## 14. Kịch bản demo đầu-cuối

1. Khách vãng lai xem dịch vụ, đăng ký CUSTOMER và đăng nhập.
2. Khách tạo thiết bị laptop và yêu cầu dịch vụ với thời gian tương lai/mô tả lỗi.
3. STAFF đăng nhập, xem booking PENDING, nhận booking, phân công kỹ thuật viên và tạo order liên kết.
4. STAFF ghi chẩn đoán/ước tính; minh họa cách xử lý đồng ý báo giá đã được thống nhất (nếu có).
5. Kỹ thuật viên/STAFF ghi chú sửa và chuyển trạng thái hợp lệ; khách đăng nhập riêng xem đúng tiến độ/lịch sử của mình.
6. STAFF ghi chi phí cuối và payment thủ công; hoàn tất theo quy tắc thanh toán đã duyệt.
7. Khách xem order hoàn tất, charge/payment; gửi review nếu triển khai.
8. ADMIN xem số lượng/doanh thu, quản lý dịch vụ/tài khoản; thử truy cập trái quyền và xác nhận bị chặn.

## 15. Quyết định còn mở — nhóm duyệt trước khi code

| ID | Cần quyết định | Mặc định đề xuất / ảnh hưởng |
|---|---|---|
| D-01 | Phiên bản Java? | Chốt Java 25 LTS; phiên bản build và JDK cục bộ phải thống nhất. |
| D-02 | STAFF có gộp lễ tân và kỹ thuật viên? | Có trong MVP; tách nếu môn yêu cầu. |
| D-03 | Tách màn hình đăng ký/đăng nhập? | Có; sơ đồ gộp cho gọn. |
| D-04 | Khách hủy ở trạng thái/thời hạn nào, có cần lý do và xử lý lặp ra sao? | Cho PENDING, có thể CONFIRMED trước khi bắt đầu; ghi actor/lý do. 8 bảng hiện chưa lưu actor/lý do hủy booking. |
| D-05 | Xóa thiết bị đã có booking? | Từ chối xóa hoặc thêm soft delete, không phá lịch sử. |
| D-06 | Trạng thái booking và repair tách riêng? Biểu diễn từ chối thế nào? | Đề xuất tách; từ chối ánh xạ booking sang CANCELLED kèm lý do; order bắt đầu CONFIRMED. Schema chưa có cột lý do quyết định. |
| D-07 | Có bắt buộc khách xác nhận báo giá trước khi sửa? | Quy trình context nói có; schema/trạng thái hiện tại chưa có cột xác nhận. Chọn bổ sung cột/status hoặc đơn giản hóa sau khi nhóm duyệt. |
| D-08 | Cho chuyển CONFIRMED thẳng COMPLETED với việc đơn giản? | Chỉ cho nếu nhóm chốt; nếu không phải qua IN_PROGRESS. |
| D-09 | Có phải thanh toán đủ mới hoàn tất? Có trả một phần/nhiều lần/hoàn tiền? | Đề xuất một payment/order trong MVP; chốt enum và điều kiện hoàn tất. UNIQUE hiện tại ngăn nhiều lần thanh toán. |
| D-10 | Kỳ và cách tính doanh thu tổng quan? | Gợi ý all-time tổng payment PAID; định nghĩa xử lý refund. |
| D-11 | Có review trong MVP? | Tùy chọn; bỏ bảng để MVP 7 bảng hoặc giữ bảng/use case/quyền nếu chọn. |
| D-12 | Đơn vị tiền và độ chính xác? | Đề xuất VND, `DECIMAL(12,0)`; DB và hiển thị phải đồng nhất. |
| D-13 | Quy ước múi giờ? | Đề xuất lưu UTC, hiển thị múi giờ môn/địa phương. |
| D-14 | Chính sách xóa FK và đảm bảo booking/customer khớp chủ device? | Hạn chế xóa bản ghi được tham chiếu; kiểm tra ở service hoặc composite FK. |

**Tính nhất quán 8 bảng:** giữ đề xuất `users`, `services`, `devices`, `bookings`, `repair_orders`, `order_history`, `payments`, `reviews` trên ERD. Nếu không chọn review, MVP có thể dùng 7 bảng; không giữ bảng không dùng chỉ để đủ số 8. Duyệt bổ sung schema nếu cần lưu chấp thuận báo giá hay lý do từ chối/hủy.

## 16. Checklist sẵn sàng triển khai

- [ ] Duyệt các quyết định còn lại D-02..D-14; chốt role, enum trạng thái, tiền, múi giờ và review.
- [ ] Thống nhất ERD, nullability, unique/FK/delete policy, tên entity/cột.
- [ ] Thống nhất route, tên trường form, hợp đồng controller/service và fragment giao diện.
- [ ] Chốt phiên bản Spring/MySQL và hướng dẫn setup; Java 25 LTS; cấu hình local không commit secret.
- [ ] Triển khai authentication, cấp role và signup công khai chỉ tạo CUSTOMER.
- [ ] Mỗi tính năng hoàn thành phải có validation server-side, kiểm tra ownership, CSRF và lỗi an toàn.
- [ ] Tạo transaction cho tiếp nhận/tạo order và cập nhật status/history.
- [ ] Triển khai payment thủ công theo quy tắc hoàn tất đã duyệt; thêm DB constraint.
- [ ] Làm trang dịch vụ/tài khoản/tổng quan admin; quyết định rõ có review không.
- [ ] Tích hợp liên tục; mỗi thành viên review luồng xuyên module của mình.
- [ ] Tạo tài khoản/dữ liệu demo; ghi hướng dẫn reset/setup/demo; diễn tập acceptance flow.

## 17. Ma trận truy vết yêu cầu

| Yêu cầu | Use Case | Nghiệm thu | Phụ trách |
|---|---|---|---|
| FR-01 | UC-01 | AC-01 | TV2 |
| FR-02 | UC-02 | AC-02 | TV1 |
| FR-03 | UC-03 | AC-03 | TV1 |
| FR-04 | UC-03 | AC-03 | TV2 |
| FR-05 | UC-04 | AC-04 | TV3 |
| FR-06 | UC-05 | AC-05 | TV3/TV4 |
| FR-07 | UC-06 | AC-06 | TV3 |
| FR-08 | UC-07 | AC-07 | TV3/TV4 |
| FR-09 | UC-08 | AC-08 | TV4 |
| FR-10 | UC-09 | AC-09 | TV4 |
| FR-11 | UC-10 | AC-10 | TV5 |
| FR-12 | UC-02, UC-12 | AC-02, AC-11 | TV1 |
| FR-13 | UC-11, UC-13 | AC-01, AC-11 | TV2/TV5 |
| FR-14 | UC-14 | AC-12 | TV5 (tùy chọn) |
| FR-15 | UC-02..UC-14 | AC-03, AC-05, AC-08 | Cả nhóm |
| FR-16 | Đầu-cuối | AC-13 | Cả nhóm |
| NFR-01..09 | Các UC liên quan | AC-03, AC-05, AC-09, AC-13 | Cả nhóm |

## 18. Nội dung được kế thừa từ context

SRS giữ kiến trúc Java/Spring/Thymeleaf/MySQL một ứng dụng, phạm vi và phần loại trừ MVP, vai trò CUSTOMER/STAFF/ADMIN, quy trình, 8 bảng đề xuất, 5 module sở hữu và kế hoạch 6 tuần. Tài liệu không khẳng định repository source đã tồn tại hoặc quyết định chưa chốt đã được nhóm duyệt.
