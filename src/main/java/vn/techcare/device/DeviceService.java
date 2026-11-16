package vn.techcare.device;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.techcare.user.User;
import vn.techcare.user.UserRepository;
import vn.techcare.booking.BookingRepository;

import java.util.List;
import java.util.Locale;

@Service
public class DeviceService {
    private final DeviceRepository devices;
    private final UserRepository users;
    private final BookingRepository bookings;

    public DeviceService(DeviceRepository devices, UserRepository users, BookingRepository bookings) {
        this.devices = devices;
        this.users = users;
        this.bookings = bookings;
    }

    public List<Device> listForCustomer(String email) {
        return devices.findByCustomerIdOrderByCreatedAtDesc(customerId(email));
    }

    @Transactional
    public void addForCustomer(String email, DeviceForm form) {
        Long customerId = customerId(email);
        devices.save(new Device(customerId, form.getDeviceName().trim(), clean(form.getModel()), clean(form.getSerialNumber())));
    }

    public Device getForCustomer(String email, Long deviceId) {
        return devices.findByIdAndCustomerId(deviceId, customerId(email))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị."));
    }

    @Transactional
    public void updateForCustomer(String email, Long deviceId, DeviceForm form) {
        Device device = getForCustomer(email, deviceId);
        device.update(form.getDeviceName().trim(), clean(form.getModel()), clean(form.getSerialNumber()));
    }

    @Transactional
    public void deleteForCustomer(String email, Long deviceId) {
        Device device = getForCustomer(email, deviceId);
        if (bookings.existsByDeviceId(deviceId)) {
            throw new IllegalArgumentException("Thiết bị đã có lịch sử đặt sửa nên không thể xóa.");
        }
        devices.delete(device);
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
