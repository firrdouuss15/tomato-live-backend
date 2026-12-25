
package com.example.demo.restaurant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RestaurantRepository
        extends JpaRepository<Restaurant, Long> {

    Optional<Restaurant> findByRestaurantCode(String restaurantCode);

    boolean existsByRestaurantCode(String restaurantCode);
}
