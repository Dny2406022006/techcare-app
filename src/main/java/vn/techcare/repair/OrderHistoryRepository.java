package vn.techcare.repair;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface OrderHistoryRepository extends JpaRepository<OrderHistory, Long> {
    List<OrderHistory> findByRepairOrderIdInOrderByCreatedAtAsc(Collection<Long> repairOrderIds);
    void deleteByRepairOrderId(Long repairOrderId);
}
