package vn.techcare.repair;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderHistoryRepository extends JpaRepository<OrderHistory, Long> {
    List<OrderHistory> findByRepairOrderIdOrderByCreatedAtAsc(Long repairOrderId);
    void deleteByRepairOrderId(Long repairOrderId);
}
