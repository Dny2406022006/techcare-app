package vn.techcare.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.catalog.ServiceRepository;
import vn.techcare.device.Device;
import vn.techcare.device.DeviceRepository;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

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
    public Long create(String email, BookingForm form) {
        Long customerId = customerId(email);
        List<Long> ids = normalizeActiveServiceIds(form.getServiceIds());
        LocalDateTime requestedAtUtc = validateFutureTime(form.getRequestedAt());
        Device device = devices.save(new Device(
                customerId,
                form.getDeviceName().trim(),
                clean(form.getModel()),
                clean(form.getSerialNumber())
        ));
        Booking saved = bookings.save(new Booking(
                customerId,
                device.getId(),
                ids,
                requestedAtUtc,
                form.getFaultDescription().trim()
        ));
        return saved.getId();
    }

    @Transactional
    public void updateForCustomer(String email, Long bookingId, BookingForm form) {
        Long customerId = customerId(email);
        Booking booking = bookings.findByIdAndCustomerIdForUpdate(bookingId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException("Chỉ có thể chỉnh sửa đơn khi chưa được duyệt.");
        }
        List<Long> ids = normalizeActiveServiceIds(form.getServiceIds());
        LocalDateTime requestedAtUtc = validateFutureTime(form.getRequestedAt());

        Long targetDeviceId = booking.getDeviceId();
        if (bookings.countByDeviceId(targetDeviceId) <= 1) {
            Device device = devices.findByIdAndCustomerId(targetDeviceId, customerId)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị của đơn."));
            device.update(form.getDeviceName().trim(), clean(form.getModel()), clean(form.getSerialNumber()));
        } else {
            // Avoid mutating a Device row shared with historical bookings.
            Device created = devices.save(new Device(
                    customerId,
                    form.getDeviceName().trim(),
                    clean(form.getModel()),
                    clean(form.getSerialNumber())
            ));
            targetDeviceId = created.getId();
        }
        booking.updatePending(targetDeviceId, ids, requestedAtUtc, form.getFaultDescription().trim());
    }

    @Transactional
    public void deleteForCustomer(String email, Long bookingId) {
        Long customerId = customerId(email);
        Booking booking = bookings.findByIdAndCustomerIdForUpdate(bookingId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy yêu cầu đặt lịch."));
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException("Chỉ có thể xoá đơn khi chưa được duyệt.");
        }
        Long deviceId = booking.getDeviceId();
        bookings.delete(booking);
        bookings.flush();
        if (!bookings.existsByDeviceId(deviceId)) {
            devices.deleteById(deviceId);
        }
    }

    private List<Long> normalizeActiveServiceIds(List<Long> rawIds) {
        List<Long> ids = rawIds == null ? List.of() : rawIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Hãy chọn ít nhất một dịch vụ.");
        }
        List<vn.techcare.catalog.Service> found = services.findAllById(ids);
        if (found.size() != ids.size() || !found.stream().allMatch(vn.techcare.catalog.Service::isActive)) {
            throw new IllegalArgumentException("Một hoặc nhiều dịch vụ không tồn tại hoặc hiện không hoạt động.");
        }
        return ids;
    }

    private LocalDateTime validateFutureTime(LocalDateTime requestedAt) {
        LocalDateTime requestedAtUtc = requestedAt
                .atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
        if (!requestedAtUtc.isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new IllegalArgumentException("Thời gian hẹn phải ở tương lai.");
        }
        return requestedAtUtc;
    }

    private Long customerId(String email) {
        return users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(User::isActive)
                .map(User::getId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
