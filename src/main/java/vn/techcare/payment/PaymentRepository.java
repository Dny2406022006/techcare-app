package vn.techcare.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Query;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRepairOrderId(Long repairOrderId);

    @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status = vn.techcare.payment.PaymentStatus.PAID")
    BigDecimal sumPaidAmount();
}
