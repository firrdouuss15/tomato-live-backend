
package com.example.demo.order;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository
        extends JpaRepository<FoodOrder, Long> {

    Optional<FoodOrder> findByIdempotencyKey(String idempotencyKey);

    List<FoodOrder> findAllByOwnerUserId(Long ownerUserId);

    Optional<FoodOrder> findByIdAndOwnerUserId(
            Long id,
            Long ownerUserId
    );
}
