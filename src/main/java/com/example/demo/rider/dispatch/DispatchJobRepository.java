
package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface DispatchJobRepository
        extends JpaRepository<DispatchJob, Long> {

    Optional<DispatchJob> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT j
            FROM DispatchJob j
            WHERE j.orderId = :orderId
            """)
    Optional<DispatchJob> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    List<DispatchJob> findByStatusOrderByCreatedAtAsc(String status);

    List<DispatchJob> findByRiderIdAndStatus(
            Long riderId,
            String status
    );
}
