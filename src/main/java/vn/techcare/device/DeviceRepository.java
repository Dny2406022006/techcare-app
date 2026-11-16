package vn.techcare.device;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {
    List<Device> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Device> findByIdAndCustomerId(Long id, Long customerId);
}
