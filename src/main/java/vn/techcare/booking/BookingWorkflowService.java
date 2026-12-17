package vn.techcare.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.repair.OrderHistory;
import vn.techcare.repair.OrderHistoryRepository;
import vn.techcare.repair.RepairOrder;
import vn.techcare.repair.RepairOrderRepository;
import vn.techcare.repair.RepairStatus;
import vn.techcare.user.Role;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class BookingWorkflowService {
    private final BookingRepository bookings;
    private final UserRepository users;
    private final RepairOrderRepository orders;
    private final OrderHistoryRepository history;

    public BookingWorkflowService(BookingRepository bookings, UserRepository users,
                                  RepairOrderRepository orders, OrderHistoryRepository history) {
        this.bookings = bookings;
        this.users = users;
        this.orders = orders;
        this.history = history;
    }

    public List<Booking> incomingBookings() {
        Map<Long, Booking> queue = new LinkedHashMap<>();
        for (Booking b : bookings.findByStatusOrderByCreatedAtAsc(BookingStatus.PENDING)) {
            queue.put(b.getId(), b);
        }
        List<RepairOrder> unclaimedConfirmed = orders.findByTechnicianIdIsNullAndStatusOrderByCreatedAtAsc(RepairStatus.CONFIRMED);
        if (!unclaimedConfirmed.isEmpty()) {
            List<Long> bookingIds = unclaimedConfirmed.stream().map(RepairOrder::getBookingId).toList();
            for (Booking b : bookings.findAllById(bookingIds)) {
                if (b.getStatus() == BookingStatus.CONFIRMED) {
                    queue.putIfAbsent(b.getId(), b);
                }
            }
        }
        return List.copyOf(queue.values());
    }

    @Transactional
    public Long claimIncoming(Long bookingId, String actorEmail) {
        User actor = staff(actorEmail);
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        if (booking.getStatus() == BookingStatus.PENDING) {
            booking.decide(BookingStatus.CONFIRMED, null, actor.getId(), LocalDateTime.now(ZoneOffset.UTC));
            RepairOrder order = new RepairOrder(booking.getId());
            order.setTechnicianId(actor.getId());
            order = orders.save(order);
            history.save(new OrderHistory(order.getId(), actor.getId(), null, RepairStatus.CONFIRMED,
                    "Tiếp nhận và nhận xử lý đơn."));
            return order.getId();
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            RepairOrder order = orders.findByBookingIdForUpdate(bookingId)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sửa chữa liên kết."));
            if (order.getStatus() != RepairStatus.CONFIRMED || order.getTechnicianId() != null) {
                throw new IllegalArgumentException("Đơn này đã có người nhận hoặc không còn chờ tiếp nhận.");
            }
            order.setTechnicianId(actor.getId());
            return order.getId();
        }
        throw new IllegalArgumentException("Yêu cầu này không còn ở trạng thái chờ tiếp nhận.");
    }

    @Transactional
    public void rejectIncomingByAdmin(Long bookingId, String adminEmail, String note) {
        User admin = adminOnly(adminEmail);
        if (note == null || note.isBlank() || note.length() > 1000) {
            throw new IllegalArgumentException("Lý do từ chối là bắt buộc và tối đa 1.000 ký tự.");
        }
        Booking booking = bookings.findByIdForUpdate(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (booking.getStatus() == BookingStatus.PENDING) {
            booking.decide(BookingStatus.CANCELLED, note.trim(), admin.getId(), now);
            return;
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            RepairOrder order = orders.findByBookingIdForUpdate(bookingId)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sửa chữa liên kết."));
            if (order.getTechnicianId() != null || order.getStatus() != RepairStatus.CONFIRMED) {
                throw new IllegalArgumentException("Đơn đã được nhận xử lý, hãy chỉnh sửa tại mục Phiếu sửa chữa của Quản trị.");
            }
            booking.decide(BookingStatus.CANCELLED, note.trim(), admin.getId(), now);
            order.transitionTo(RepairStatus.CANCELLED);
            history.save(new OrderHistory(order.getId(), admin.getId(), RepairStatus.CONFIRMED, RepairStatus.CANCELLED,
                    note.trim()));
            return;
        }
        throw new IllegalArgumentException("Yêu cầu này đã được xử lý.");
    }

    private User staff(String email) {
        User user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản không hoạt động."));
        if (user.getRole() != Role.STAFF && user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Bạn không có quyền xử lý yêu cầu này.");
        }
        return user;
    }

    private User adminOnly(String email) {
        User user = staff(email);
        if (user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Chỉ Quản trị viên mới có quyền từ chối đơn.");
        }
        return user;
    }
}
