package com.example.demo.rider.dispatch;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RiderLocationRepository
        extends JpaRepository<RiderLocation, Long> {

    Optional<RiderLocation>
    findTopByRiderIdOrderByRecordedAtDesc(Long riderId);

    List<RiderLocation>
    findByRiderIdOrderByRecordedAtDesc(Long riderId);
}