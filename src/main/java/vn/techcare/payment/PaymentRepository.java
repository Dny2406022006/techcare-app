package vn.techcare.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRepairOrderId(Long repairOrderId);
    List<Payment> findByRepairOrderIdIn(Collection<Long> repairOrderIds);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = vn.techcare.payment.PaymentStatus.PAID")
    BigDecimal sumPaidAmount();
}
