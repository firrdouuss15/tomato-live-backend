
package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DispatchOutboxRepository
        extends JpaRepository<DispatchOutboxEvent, Long> {

    List<DispatchOutboxEvent> findByStatusOrderByCreatedAtAsc(
            String status
    );
}
