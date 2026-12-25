
package com.example.demo.rider.dispatch;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class RiderService {

    private final RiderRepository riderRepository;

    public RiderService(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Transactional
    public Rider createRider(Rider rider) {

        if (rider == null) {
            throw new IllegalStateException("Rider details are required");
        }

        if (rider.getRiderCode() == null ||
                rider.getRiderCode().isBlank()) {
            throw new IllegalStateException("Rider code is required");
        }

        if (rider.getName() == null ||
                rider.getName().isBlank()) {
            throw new IllegalStateException("Rider name is required");
        }

        if (rider.getPhoneNumber() == null ||
                rider.getPhoneNumber().isBlank()) {
            throw new IllegalStateException("Phone number is required");
        }

        rider.setRiderCode(rider.getRiderCode().trim());
        rider.setName(rider.getName().trim());
        rider.setPhoneNumber(rider.getPhoneNumber().trim());

        if (riderRepository.existsByRiderCode(rider.getRiderCode())) {
            throw new IllegalStateException("Rider code already exists");
        }

        if (riderRepository.existsByPhoneNumber(rider.getPhoneNumber())) {
            throw new IllegalStateException("Phone number already exists");
        }

        if (rider.getMaxCapacity() == null) {
            rider.setMaxCapacity(3);
        }

        if (rider.getMaxCapacity() <= 0) {
            throw new IllegalStateException(
                    "Maximum capacity must be greater than zero"
            );
        }

        rider.setAvailabilityStatus("OFFLINE");
        rider.setCurrentLoad(0);
        rider.setEnabled(true);

        return riderRepository.save(rider);
    }

    @Transactional(readOnly = true)
    public List<Rider> getAllRiders() {
        return riderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Rider getRiderById(Long riderId) {
        return riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new IllegalStateException("Rider not found")
                );
    }

    @Transactional
    public Rider updateAvailability(Long riderId, String status) {

        if (status == null || status.isBlank()) {
            throw new IllegalStateException(
                    "Availability status is required"
            );
        }

        String normalizedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        if (!normalizedStatus.equals("AVAILABLE") &&
                !normalizedStatus.equals("OFFLINE")) {
            throw new IllegalStateException(
                    "Status must be AVAILABLE or OFFLINE"
            );
        }

        Rider rider = riderRepository.findByIdForUpdate(riderId)
                .orElseThrow(() ->
                        new IllegalStateException("Rider not found")
                );

        if ("AVAILABLE".equals(normalizedStatus)) {

            if (!rider.isEnabled()) {
                throw new IllegalStateException(
                        "Disabled rider cannot become available"
                );
            }

            if (rider.getCurrentLoad() >= rider.getMaxCapacity()) {
                throw new IllegalStateException(
                        "Rider has reached maximum capacity"
                );
            }
        }

        rider.setAvailabilityStatus(normalizedStatus);

        return riderRepository.save(rider);
    }
}
