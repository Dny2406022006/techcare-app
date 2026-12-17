# TechCare — Bối cảnh dự án

> Hướng dẫn dự án, không thay thế mã nguồn hay SRS đã được nhóm thống nhất. Tài liệu và trao đổi dự án dùng tiếng Việt; tên code/schema/API giữ tiếng Anh để nhất quán.

## Mục đích và công nghệ

TechCare là ứng dụng web Java cho trung tâm sửa chữa máy tính, làm MVP cho môn Công nghệ Java với nhóm 5 sinh viên. Khách hàng gửi yêu cầu lịch và theo dõi sửa chữa; nhân viên tiếp nhận, phân công, chẩn đoán/báo giá, cập nhật trạng thái và ghi nhận thanh toán.

Stack hiện tại: Java 25 LTS; Spring Boot 3.x, Spring MVC, Spring Data JPA/Hibernate, Spring Security, Thymeleaf, HTML/CSS, Bootstrap 5, MySQL, Maven, Git/GitHub. Dùng một ứng dụng MVC render phía máy chủ. Nếu source có sẵn, giữ phiên bản và quy ước; không nâng dependency hoặc tách dịch vụ khi chưa có lý do.

## Phạm vi MVP

- Dịch vụ công khai và giá tham khảo.
- Đăng ký/đăng nhập, hồ sơ khách hàng và thiết bị.
- Tạo booking gồm thiết bị, dịch vụ, thời gian mong muốn, mô tả sự cố.
- Nhân viên tiếp nhận, phân công kỹ thuật viên, ghi chẩn đoán/báo giá/ghi chú, cập nhật trạng thái.
- Khách xem booking/order/lịch sử của chính mình.
- Ghi nhận thanh toán thủ công; ADMIN quản lý dịch vụ/tài khoản, xem tổng quan số lượng và doanh thu đã ghi nhận.
- Validation phía máy chủ, phân quyền, lỗi dễ hiểu, setup và demo cục bộ.

Ngoài phạm vi trừ khi nhóm chốt thêm: cổng thanh toán, kho linh kiện, nhiều chi nhánh, thông báo, ảnh, hóa đơn PDF, phân tích chuyên sâu, mobile app, REST API client riêng, tối ưu điều phối.

## Vai trò

- `CUSTOMER`: dịch vụ công khai; quản lý hồ sơ/thiết bị của mình; tạo và theo dõi booking/order của mình; hủy khi đủ điều kiện; review nếu được chọn.
- `STAFF`: xử lý yêu cầu, phân công kỹ thuật viên, chẩn đoán/báo giá/ghi chú, trạng thái và payment. Giả định MVP gộp nhân viên quầy và kỹ thuật viên.
- `ADMIN`: quản lý tài khoản/role, dịch vụ, mọi booking/order/phân công và thống kê cơ bản; có thể làm nghiệp vụ STAFF.
- Signup công khai chỉ tạo CUSTOMER. Không cấp STAFF/ADMIN từ form đăng ký.

## Quy trình và trạng thái đề xuất

Khách đăng nhập, chọn dịch vụ/thiết bị và gửi booking → nhân viên xác nhận hoặc từ chối có lý do → khi nhận thì tạo tối đa một repair order, phân công kỹ thuật viên → ghi chẩn đoán/ước tính và xử lý chấp thuận báo giá theo quyết định nhóm → cập nhật trạng thái/history → ghi chi phí cuối/payment thủ công → hoàn tất, khách xem kết quả và review nếu có.

Trạng thái đề xuất: booking `PENDING → CONFIRMED` hoặc `CANCELLED`; repair `CONFIRMED → IN_PROGRESS → COMPLETED`, có thể hủy theo chính sách. Chuyển trạng thái phải kiểm tra ở service layer. Nhóm phải chốt riêng quy tắc hủy, báo giá, thanh toán và cho phép hoàn tất trực tiếp hay không.

## Schema đề xuất: 8 bảng

`users(id, full_name, email unique, password_hash, phone, role, active, timestamps)`; `services(id, name, description, base_price, active, timestamps)`; `devices(id, customer_id, device_name, model, serial_number nullable, timestamps)`; `bookings(id, customer_id, device_id, service_id, requested_at, fault_description, status, created_at)`; `repair_orders(id, booking_id unique, technician_id nullable, diagnosis, repair_note, estimated_cost, final_cost, status, timestamps)`; `order_history(id, repair_order_id, changed_by, old_status, new_status, note, created_at)`; `payments(id, repair_order_id unique trong MVP, amount, method, status, paid_at, timestamps)`; `reviews(id, repair_order_id unique, customer_id, rating, comment, created_at)`.

Quan hệ: users 1:N devices/bookings; services 1:N bookings; devices 1:N bookings; bookings 1:0..1 repair_orders; users 1:N repair_orders với vai trò technician; repair_orders 1:N order_history; users 1:N history actor; repair_orders 1:0..1 payments và reviews. Review tùy chọn; nếu bỏ thì dùng 7 bảng thay vì giữ bảng không dùng. Chốt xem booking lưu device FK hay snapshot, trạng thái booking/repair tách hay chung, payment một hay nhiều lần.

## Kiến trúc và quy ước

- Controller xử lý route/form/view; gọi service, không gọi repository trực tiếp.
- Service giữ luật nghiệp vụ, transaction, kiểm tra owner và chuyển trạng thái.
- Repository là truy vấn Spring Data JPA; entity ánh xạ DB.
- Chỉ tạo form/DTO khi cần tách input/output khỏi entity; không tạo lớp máy móc.
- Thymeleaf render server-side; JavaScript tối giản. Giữ cấu trúc package có sẵn nếu repository đã định hình.
- Validate toàn bộ input ở server; encode password; giữ CSRF; kiểm tra role và object ownership để chặn IDOR; không log secret; xử lý an toàn lỗi.
- Dùng transaction cho tạo order/history và payment/completion; DB có PK/FK/unique phù hợp; dùng DECIMAL cho tiền.
- Kiểm tra repository/build/schema trước khi sửa code; thay đổi nhỏ nhất, không thêm scope/dependency tùy tiện.

## Phân công đề xuất

1. User và security: đăng ký/đăng nhập, hồ sơ, role, route access, tài khoản.
2. Dịch vụ và thiết bị: catalogue, admin service, customer device.
3. Booking: form/list/owner checks/intake views.
4. Repair: order, assignment, diagnosis/estimate, transitions/history.
5. Payment và tích hợp: manual payment, summary, demo data/docs; tích hợp là trách nhiệm chung.

Chốt tên field, enum, route, form và fragment giao diện trước khi code song song. Dùng feature branch, commit nhỏ, review contract chung, tích hợp liên tục.

## Mốc gợi ý 6 tuần

1. Chốt workflow, role, ERD, acceptance và Git.
2. Khởi tạo app, MySQL, schema/entity, authentication/layout.
3. Catalogue, device, booking, validation/ownership.
4. Intake, assignment, repair/history, quote/final cost/payment.
5. Tracking, admin summary, quyền và luồng tích hợp.
6. Sửa lỗi, setup/demo, dữ liệu mẫu, báo cáo/thuyết trình.

## Tiêu chí hoàn thành

Khách đăng ký, xem dịch vụ, quản lý thiết bị, tạo booking, chỉ xem dữ liệu của mình; staff tiếp nhận/phân công/chẩn đoán/cập nhật status; admin quản lý tài khoản/dịch vụ/tổng quan; manual payment và completion hiển thị đúng; truy cập sai ID/quyền bị chặn; project chạy theo hướng dẫn và demo được từ yêu cầu đến tracking sau sửa chữa.

## Hướng dẫn cho trợ lý code

Đọc tài liệu và kiểm tra source thực tế trước khi sửa; xem repository là sự thật về triển khai. Nêu assumption, không tự chốt quyết định ảnh hưởng schema/quyền/workflow. Giữ phong cách hiện có, chỉ đổi phần được yêu cầu, không thêm tính năng/dependency/abstraction không cần thiết. Báo cáo phần đổi, kiểm tra đã làm và quyết định còn mở.
