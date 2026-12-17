package vn.techcare.repair;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.List;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {
    Optional<RepairOrder> findByBookingId(Long bookingId);
    List<RepairOrder> findAllByOrderByCreatedAtDesc();
    List<RepairOrder> findByTechnicianIdOrderByCreatedAtDesc(Long technicianId);
    List<RepairOrder> findByTechnicianIdIsNullAndStatusOrderByCreatedAtAsc(RepairStatus status);
    long countByStatus(RepairStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RepairOrder r where r.id = :id")
    Optional<RepairOrder> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RepairOrder r where r.bookingId = :bookingId")
    Optional<RepairOrder> findByBookingIdForUpdate(@Param("bookingId") Long bookingId);
}
