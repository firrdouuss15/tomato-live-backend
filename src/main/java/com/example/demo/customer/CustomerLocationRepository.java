package com.example.demo.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CustomerLocationRepository
        extends JpaRepository<CustomerLocation, Long> {

    Optional<CustomerLocation> findByCustomerId(String customerId);
}