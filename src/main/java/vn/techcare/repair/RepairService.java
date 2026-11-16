package vn.techcare.repair;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.booking.Booking;
import vn.techcare.booking.BookingRepository;
import vn.techcare.payment.Payment;
import vn.techcare.payment.PaymentForm;
import vn.techcare.payment.PaymentRepository;
import vn.techcare.payment.PaymentStatus;
import vn.techcare.user.Role;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

@Service
public class RepairService {
    private final RepairOrderRepository orders;
    private final BookingRepository bookings;
    private final OrderHistoryRepository history;
    private final PaymentRepository payments;
    private final UserRepository users;

    public RepairService(RepairOrderRepository orders, BookingRepository bookings, OrderHistoryRepository history,
                         PaymentRepository payments, UserRepository users) {
        this.orders = orders;
        this.bookings = bookings;
        this.history = history;
        this.payments = payments;
        this.users = users;
    }

    public List<RepairOrder> listForStaff(String email) {
        staff(email);
        return orders.findAllByOrderByCreatedAtDesc();
    }

    public RepairOrder getForStaff(String email, Long orderId) {
        staff(email);
        return load(orderId);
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

    public List<User> technicians() {
        return users.findByRoleAndActiveTrueOrderByFullNameAsc(Role.STAFF);
    }

    @Transactional
    public void assignTechnician(Long orderId, String actorEmail, Long technicianId) {
        staff(actorEmail);
        RepairOrder order = locked(orderId);
        if (order.getStatus() == RepairStatus.COMPLETED || order.getStatus() == RepairStatus.CANCELLED) {
            throw new IllegalArgumentException("Không thể đổi kỹ thuật viên cho phiếu đã kết thúc.");
        }
        User technician = users.findById(technicianId).filter(User::isActive)
                .filter(user -> user.getRole() == Role.STAFF)
                .orElseThrow(() -> new IllegalArgumentException("Kỹ thuật viên không tồn tại hoặc không hoạt động."));
        order.setTechnicianId(technician.getId());
    }

    @Transactional
    public void updateDiagnosis(Long orderId, String email, DiagnosisForm form) {
        staff(email);
        RepairOrder order = locked(orderId);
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
        RepairStatus current = order.getStatus();
        if (target == null || target == current || current == RepairStatus.COMPLETED || current == RepairStatus.CANCELLED) {
            throw new IllegalArgumentException("Trạng thái phiếu sửa chữa không hợp lệ.");
        }
        if (target == RepairStatus.IN_PROGRESS) {
            if (current != RepairStatus.CONFIRMED || order.getQuoteStatus() != QuoteStatus.APPROVED) {
                throw new IllegalArgumentException("Chỉ bắt đầu sửa sau khi khách đã duyệt báo giá.");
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
                if (booking.getStatus() != vn.techcare.booking.BookingStatus.CONFIRMED) {
                    throw new IllegalArgumentException("Booking liên kết không còn ở trạng thái CONFIRMED.");
                }
                booking.decide(vn.techcare.booking.BookingStatus.CANCELLED, note.trim(), actor.getId(), LocalDateTime.now(ZoneOffset.UTC));
            }
        } else {
            throw new IllegalArgumentException("Chuyển trạng thái không được hỗ trợ.");
        }
        order.transitionTo(target);
        history.save(new OrderHistory(orderId, actor.getId(), current, target, clean(note)));
    }

    @Transactional
    public void recordPayment(Long orderId, String email, PaymentForm form) {
        staff(email);
        RepairOrder order = locked(orderId);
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
