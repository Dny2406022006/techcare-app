package vn.techcare.repair;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {
    Optional<RepairOrder> findByBookingId(Long bookingId);
    List<RepairOrder> findByBookingIdIn(Collection<Long> bookingIds);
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
