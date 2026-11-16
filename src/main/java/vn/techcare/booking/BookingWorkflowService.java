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
import java.util.List;
import java.util.Locale;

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

    public List<Booking> pendingBookings() {
        return bookings.findByStatusOrderByCreatedAtAsc(BookingStatus.PENDING);
    }

    @Transactional
    public void confirm(Long bookingId, String actorEmail) {
        Booking booking = pendingBooking(bookingId);
        User actor = staff(actorEmail);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        booking.decide(BookingStatus.CONFIRMED, null, actor.getId(), now);
        RepairOrder order = orders.save(new RepairOrder(booking.getId()));
        history.save(new OrderHistory(order.getId(), actor.getId(), null, RepairStatus.CONFIRMED, "Tiếp nhận booking."));
    }

    @Transactional
    public void reject(Long bookingId, String actorEmail, String note) {
        Booking booking = pendingBooking(bookingId);
        User actor = staff(actorEmail);
        if (note == null || note.isBlank() || note.length() > 1000) {
            throw new IllegalArgumentException("Lý do từ chối là bắt buộc và tối đa 1.000 ký tự.");
        }
        booking.decide(BookingStatus.CANCELLED, note.trim(), actor.getId(), LocalDateTime.now(ZoneOffset.UTC));
    }

    private Booking pendingBooking(Long id) {
        Booking booking = bookings.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        if (booking.getStatus() != BookingStatus.PENDING) throw new IllegalArgumentException("Yêu cầu này đã được xử lý.");
        return booking;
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
}
