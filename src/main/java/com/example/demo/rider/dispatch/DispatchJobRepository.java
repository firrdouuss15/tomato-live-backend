
package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DispatchJobRepository
        extends JpaRepository<DispatchJob, Long> {

    Optional<DispatchJob> findByOrderId(Long orderId);

    @Query(value = """
            SELECT *
            FROM dispatch_jobs
            WHERE order_id = :orderId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<DispatchJob> findByOrderIdForUpdate(
            @Param("orderId") Long orderId
    );

    List<DispatchJob> findByStatusOrderByCreatedAtAsc(String status);

    List<DispatchJob> findByRiderIdAndStatus(
            Long riderId,
            String status
    );
}
