package vn.techcare.repair;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingRepository;
import vn.techcare.booking.BookingStatus;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.device.Device;
import vn.techcare.device.DeviceRepository;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentMethod;
import vn.techcare.payment.PaymentRepository;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.user.Role;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class RepairService {
    private final RepairOrderRepository orders;
    private final BookingRepository bookings;
    private final OrderHistoryRepository history;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final DeviceRepository devices;
    private final ServiceRepository services;

    public RepairService(RepairOrderRepository orders, BookingRepository bookings, OrderHistoryRepository history,
                         PaymentRepository payments, UserRepository users,
                         DeviceRepository devices, ServiceRepository services) {
        this.orders = orders;
        this.bookings = bookings;
        this.history = history;
        this.payments = payments;
        this.users = users;
        this.devices = devices;
        this.services = services;
    }

    public List<RepairOrder> listClaimedByActor(String email) {
        User actor = staff(email);
        return orders.findByTechnicianIdOrderByCreatedAtDesc(actor.getId());
    }

    public RepairOrder getForStaff(String email, Long orderId) {
        User actor = staff(email);
        RepairOrder order = load(orderId);
        requireAssignedTechnicianOrAdmin(actor, order);
        return order;
    }

    public RepairOrder getForCustomer(String email, Long orderId) {
        Long customerId = activeUser(email).getId();
        RepairOrder order = load(orderId);
        if (bookings.findByIdAndCustomerId(order.getBookingId(), customerId).isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy phiếu sửa chữa.");
        }
        return order;
    }

    public List<OrderHistory> historyFor(Long orderId) {
        return history.findByRepairOrderIdOrderByCreatedAtAsc(orderId);
    }

    public Payment paymentFor(Long orderId) {
        return payments.findByRepairOrderId(orderId).orElse(null);
    }

    public List<User> assignableStaff() {
        return users.findByRoleInAndActiveTrueOrderByFullNameAsc(List.of(Role.STAFF, Role.ADMIN));
    }

    @Transactional
    public void updateDiagnosis(Long orderId, String email, DiagnosisForm form) {
        User actor = staff(email);
        RepairOrder order = locked(orderId);
        requireAssignedTechnicianOrAdmin(actor, order);
        if (order.getStatus() != RepairStatus.CONFIRMED) {
            throw new IllegalArgumentException("Chỉ cập nhật chẩn đoán khi phiếu đang ở trạng thái CONFIRMED.");
        }
        if (order.getQuoteStatus() == QuoteStatus.PENDING || order.getQuoteStatus() == QuoteStatus.APPROVED) {
            throw new IllegalArgumentException("Báo giá đang chờ hoặc đã được khách duyệt, không thể ghi đè.");
        }
        requireMoney(form.getEstimatedCost());
        order.updateDiagnosis(form.getDiagnosis().trim(), clean(form.getRepairNote()), form.getEstimatedCost());
    }

    @Transactional
    public void decideQuote(Long orderId, String email, QuoteStatus decision) {
        if (decision != QuoteStatus.APPROVED && decision != QuoteStatus.REJECTED) {
            throw new IllegalArgumentException("Quyết định báo giá không hợp lệ.");
        }
        User actor = activeUser(email);
        RepairOrder order = locked(orderId);
        if (bookings.findByIdAndCustomerId(order.getBookingId(), actor.getId()).isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy báo giá.");
        }
        if (order.getStatus() != RepairStatus.CONFIRMED || order.getQuoteStatus() != QuoteStatus.PENDING) {
            throw new IllegalArgumentException("Báo giá không còn chờ quyết định.");
        }
        order.decideQuote(decision, actor.getId(), LocalDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public void transition(Long orderId, String email, RepairStatus target, String note) {
        User actor = staff(email);
        RepairOrder order = locked(orderId);
        requireAssignedTechnicianOrAdmin(actor, order);
        RepairStatus current = order.getStatus();
        if (target == null || target == current || current == RepairStatus.COMPLETED || current == RepairStatus.CANCELLED) {
            throw new IllegalArgumentException("Trạng thái phiếu sửa chữa không hợp lệ.");
        }
        if (target == RepairStatus.IN_PROGRESS) {
            if (current != RepairStatus.CONFIRMED || order.getQuoteStatus() != QuoteStatus.APPROVED) {
                throw new IllegalArgumentException("Chỉ bắt đầu sửa sau khi khách đã duyệt báo giá.");
            }
            if (order.getTechnicianId() == null) {
                throw new IllegalArgumentException("Cần bấm 'Nhận đơn' trước khi bắt đầu sửa chữa.");
            }
        } else if (target == RepairStatus.COMPLETED) {
            if (current != RepairStatus.IN_PROGRESS || order.getFinalCost() == null || paymentUnpaid(orderId)) {
                throw new IllegalArgumentException("Cần có chi phí cuối cùng và thanh toán PAID trước khi hoàn tất.");
            }
        } else if (target == RepairStatus.CANCELLED) {
            if (current != RepairStatus.CONFIRMED && current != RepairStatus.IN_PROGRESS) {
                throw new IllegalArgumentException("Không thể hủy phiếu ở trạng thái này.");
            }
            requireNote(note);
            if (current == RepairStatus.CONFIRMED) {
                Booking booking = bookings.findByIdForUpdate(order.getBookingId())
                        .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy booking liên kết."));
                if (booking.getStatus() != BookingStatus.CONFIRMED) {
                    throw new IllegalArgumentException("Booking liên kết không còn ở trạng thái CONFIRMED.");
                }
                booking.decide(BookingStatus.CANCELLED, note.trim(), actor.getId(), LocalDateTime.now(ZoneOffset.UTC));
            }
        } else {
            throw new IllegalArgumentException("Chuyển trạng thái không được hỗ trợ.");
        }
        order.transitionTo(target);
        history.save(new OrderHistory(orderId, actor.getId(), current, target, clean(note)));
    }

    @Transactional
    public void recordPayment(Long orderId, String email, PaymentForm form) {
        User actor = staff(email);
        RepairOrder order = locked(orderId);
        requireAssignedTechnicianOrAdmin(actor, order);
        if (order.getStatus() != RepairStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Chỉ ghi nhận thanh toán khi đang sửa chữa.");
        }
        requireMoney(form.getFinalCost());
        Payment existing = payments.findByRepairOrderId(orderId).orElse(null);
        if (existing != null && existing.getStatus() == PaymentStatus.PAID) {
            throw new IllegalArgumentException("Thanh toán đã được ghi nhận; không thể sửa hoặc ghi lần hai.");
        }
        order.setFinalCost(form.getFinalCost());
        PaymentStatus status = form.isPaid() ? PaymentStatus.PAID : PaymentStatus.UNPAID;
        Payment payment = existing == null
                ? new Payment(orderId, form.getFinalCost(), form.getMethod(), status)
                : existing;
        payment.update(form.getFinalCost(), form.getMethod(), status);
        payments.save(payment);
    }

    @Transactional
    public void updateFullByAdmin(Long bookingId, String adminEmail, AdminOrderForm form) {
        User admin = requireAdmin(adminEmail);
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn đặt lịch."));
        List<Long> serviceIds = form.getServiceIds() == null ? List.of()
                : form.getServiceIds().stream().filter(Objects::nonNull).distinct().toList();
        if (serviceIds.isEmpty() || services.findAllById(serviceIds).size() != serviceIds.size()) {
            throw new IllegalArgumentException("Dịch vụ đã chọn không tồn tại.");
        }
        if (form.getEstimatedCost() != null) requireMoney(form.getEstimatedCost());
        if (form.getFinalCost() != null) requireMoney(form.getFinalCost());

        Long targetDeviceId = booking.getDeviceId();
        if (bookings.countByDeviceId(targetDeviceId) <= 1) {
            Device device = devices.findByIdAndCustomerId(targetDeviceId, booking.getCustomerId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị của đơn."));
            device.update(form.getDeviceName().trim(), clean(form.getModel()), clean(form.getSerialNumber()));
        } else {
            Device created = devices.save(new Device(
                    booking.getCustomerId(),
                    form.getDeviceName().trim(),
                    clean(form.getModel()),
                    clean(form.getSerialNumber())
            ));
            targetDeviceId = created.getId();
        }

        LocalDateTime nowUtc = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime requestedAtUtc = form.getRequestedAt()
                .atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
        booking.updateByAdmin(
                targetDeviceId,
                serviceIds,
                requestedAtUtc,
                form.getFaultDescription().trim(),
                form.getBookingStatus(),
                clean(form.getDecisionNote()),
                admin.getId(),
                nowUtc
        );

        RepairOrder existingOrder = orders.findByBookingId(bookingId).orElse(null);
        if (form.getBookingStatus() == BookingStatus.PENDING) {
            if (existingOrder != null) {
                deleteOrderChildrenAndOrder(existingOrder);
            }
            return;
        }

        if (existingOrder == null && form.getBookingStatus() == BookingStatus.CONFIRMED) {
            existingOrder = orders.save(new RepairOrder(bookingId));
            history.save(new OrderHistory(existingOrder.getId(), admin.getId(), null, RepairStatus.CONFIRMED,
                    "Admin duyệt và tạo phiếu sửa chữa."));
        }
        if (existingOrder == null) {
            return;
        }

        RepairStatus targetOrderStatus = form.getOrderStatus() != null ? form.getOrderStatus() : existingOrder.getStatus();
        if (targetOrderStatus == RepairStatus.IN_PROGRESS && form.getQuoteStatus() != QuoteStatus.APPROVED) {
            throw new IllegalArgumentException("Trạng thái 'Đang sửa chữa' yêu cầu báo giá ở mức 'Khách đã đồng ý'.");
        }
        if (form.getPaymentStatus() != null && form.getFinalCost() == null) {
            throw new IllegalArgumentException("Hãy nhập chi phí cuối cùng khi ghi nhận thanh toán.");
        }

        if (existingOrder.getStatus() != targetOrderStatus) {
            history.save(new OrderHistory(existingOrder.getId(), admin.getId(), existingOrder.getStatus(),
                    targetOrderStatus, "Admin chỉnh sửa thông tin đơn."));
        }
        existingOrder.updateByAdmin(
                form.getTechnicianId(),
                clean(form.getDiagnosis()),
                clean(form.getRepairNote()),
                form.getEstimatedCost(),
                form.getFinalCost(),
                targetOrderStatus,
                form.getQuoteStatus(),
                admin.getId(),
                nowUtc
        );

        Payment existingPayment = payments.findByRepairOrderId(existingOrder.getId()).orElse(null);
        if (form.getPaymentStatus() == null) {
            if (existingPayment != null) {
                payments.delete(existingPayment);
            }
        } else {
            PaymentMethod method = form.getPaymentMethod() != null ? form.getPaymentMethod() : PaymentMethod.CASH;
            Payment payment = existingPayment == null
                    ? new Payment(existingOrder.getId(), form.getFinalCost(), method, form.getPaymentStatus())
                    : existingPayment;
            payment.update(form.getFinalCost(), method, form.getPaymentStatus());
            payments.save(payment);
        }
    }

    @Transactional
    public void deleteFullByAdmin(Long bookingId, String adminEmail) {
        requireAdmin(adminEmail);
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn cần xóa."));
        orders.findByBookingId(bookingId).ifPresent(this::deleteOrderChildrenAndOrder);
        Long deviceId = booking.getDeviceId();
        bookings.delete(booking);
        bookings.flush();
        if (!bookings.existsByDeviceId(deviceId)) {
            devices.deleteById(deviceId);
        }
    }

    private void deleteOrderChildrenAndOrder(RepairOrder order) {
        payments.findByRepairOrderId(order.getId()).ifPresent(payments::delete);
        history.deleteByRepairOrderId(order.getId());
        payments.flush();
        orders.delete(order);
        orders.flush();
    }

    private boolean paymentUnpaid(Long orderId) {
        return payments.findByRepairOrderId(orderId).map(p -> p.getStatus() != PaymentStatus.PAID).orElse(true);
    }

    private RepairOrder load(Long id) {
        return orders.findById(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sửa chữa."));
    }

    private RepairOrder locked(Long id) {
        return orders.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sửa chữa."));
    }

    private User staff(String email) {
        User user = activeUser(email);
        if (user.getRole() != Role.STAFF && user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Bạn không có quyền xử lý phiếu này.");
        }
        return user;
    }

    private void requireAssignedTechnicianOrAdmin(User actor, RepairOrder order) {
        if (actor.getRole() != Role.ADMIN && !actor.getId().equals(order.getTechnicianId())) {
            throw new IllegalArgumentException("Chỉ nhân viên đã nhận đơn này mới được xem và xử lý.");
        }
    }

    private User requireAdmin(String email) {
        User user = activeUser(email);
        if (user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Chỉ ADMIN mới được sửa hoặc xóa toàn bộ đơn.");
        }
        return user;
    }

    private User activeUser(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT)).filter(User::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không hoạt động."));
    }

    private void requireMoney(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.stripTrailingZeros().scale() > 0
                || amount.precision() > 12) {
            throw new IllegalArgumentException("Chi phí phải là số VND nguyên từ 0 đến 999.999.999.999.");
        }
    }

    private void requireNote(String note) {
        if (note == null || note.isBlank() || note.length() > 1000) {
            throw new IllegalArgumentException("Lý do hủy bắt buộc và tối đa 1.000 ký tự.");
        }
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
