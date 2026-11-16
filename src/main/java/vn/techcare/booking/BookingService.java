package vn.techcare.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.device.DeviceRepository;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;

import java.util.List;
import java.util.Locale;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

@Service
public class BookingService {
    private final BookingRepository bookings;
    private final UserRepository users;
    private final DeviceRepository devices;
    private final ServiceRepository services;

    public BookingService(BookingRepository bookings, UserRepository users, DeviceRepository devices, ServiceRepository services) {
        this.bookings = bookings;
        this.users = users;
        this.devices = devices;
        this.services = services;
    }

    public List<Booking> listForCustomer(String email) {
        return bookings.findByCustomerIdOrderByCreatedAtDesc(customerId(email));
    }

    public Booking getForCustomer(String email, Long bookingId) {
        return bookings.findByIdAndCustomerId(bookingId, customerId(email))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
    }

    @Transactional
    public void cancelForCustomer(String email, Long bookingId) {
        Long customerId = customerId(email);
        Booking booking = bookings.findByIdAndCustomerIdForUpdate(bookingId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException("Chỉ có thể hủy yêu cầu đang chờ xác nhận.");
        }
        booking.decide(BookingStatus.CANCELLED, "Khách hàng hủy yêu cầu.", customerId, LocalDateTime.now(ZoneOffset.UTC));
    }

    @Transactional
    public Long create(String email, BookingForm form) {
        Long customerId = customerId(email);
        if (devices.findByIdAndCustomerId(form.getDeviceId(), customerId).isEmpty()) {
            throw new IllegalArgumentException("Thiết bị không tồn tại hoặc không thuộc tài khoản của bạn.");
        }
        if (services.findByIdAndActiveTrue(form.getServiceId()).isEmpty()) {
            throw new IllegalArgumentException("Dịch vụ không tồn tại hoặc hiện không hoạt động.");
        }
        LocalDateTime requestedAtUtc = form.getRequestedAt()
                .atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
        if (!requestedAtUtc.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new IllegalArgumentException("Thời gian hẹn phải ở tương lai.");
        }
        Booking saved = bookings.save(new Booking(customerId, form.getDeviceId(), form.getServiceId(),
                requestedAtUtc, form.getFaultDescription().trim()));
        return saved.getId();
    }

    private Long customerId(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isActive)
                .map(User::getId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }
}
