
package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query(value = """
            SELECT *
            FROM riders
            WHERE id = :riderId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Rider> findByIdForUpdate(
            @Param("riderId") Long riderId
    );

    @Query(value = """
            SELECT *
            FROM riders
            WHERE availability_status = 'AVAILABLE'
              AND enabled = true
              AND current_load < max_capacity
            ORDER BY id ASC
            FOR UPDATE
            """, nativeQuery = true)
    List<Rider> findAvailableRidersForUpdate();
}
