package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface RiderRepository extends JpaRepository<Rider, Long> {

    Optional<Rider> findByRiderCode(String riderCode);

    Optional<Rider> findByPhoneNumber(String phoneNumber);

    boolean existsByRiderCode(String riderCode);

    boolean existsByPhoneNumber(String phoneNumber);

    List<Rider> findByAvailabilityStatusAndEnabledTrue(
            String availabilityStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM Rider r
            WHERE r.id = :riderId
            """)
    Optional<Rider> findByIdForUpdate(@Param("riderId") Long riderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r
        FROM Rider r
        WHERE r.availabilityStatus = 'AVAILABLE'
          AND r.enabled = true
          AND r.currentLoad < r.maxCapacity
        ORDER BY r.id ASC
        """)
    List<Rider> findAvailableRidersForUpdate();
}
