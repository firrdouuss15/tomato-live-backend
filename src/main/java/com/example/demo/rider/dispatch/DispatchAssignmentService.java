
package com.example.demo.rider.dispatch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DispatchAssignmentService {

    private static final Logger log =
            LoggerFactory.getLogger(DispatchAssignmentService.class);

    private final DispatchJobRepository dispatchJobRepository;
    private final RiderRepository riderRepository;

    public DispatchAssignmentService(
            DispatchJobRepository dispatchJobRepository,
            RiderRepository riderRepository
    ) {
        this.dispatchJobRepository = dispatchJobRepository;
        this.riderRepository = riderRepository;
    }

    @Transactional
    public DispatchJob assignRider(Long orderId) {

        log.info("Starting rider assignment for order {}", orderId);

        DispatchJob job = dispatchJobRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Dispatch job not found for order: " + orderId
                        )
                );

        // Prevent assigning the same order twice
        if ("ASSIGNED".equals(job.getStatus())
                && job.getRiderId() != null) {

            log.info(
                    "Order {} is already assigned to rider {}",
                    orderId,
                    job.getRiderId()
            );

            return job;
        }

        // Lock eligible riders and check their capacity
        List<Rider> availableRiders =
                riderRepository.findAvailableRidersForUpdate();

        log.info(
                "DISPATCH DEBUG: orderId={}, eligibleRiders={}",
                orderId,
                availableRiders.size()
        );

        if (availableRiders.isEmpty()) {

            log.warn(
                    "No eligible riders found for order {}",
                    orderId
            );

            job.setStatus("WAITING_FOR_RIDER");
            job.setAttemptCount(job.getAttemptCount() + 1);
            job.setLastError(
                    "No available rider with sufficient capacity"
            );

            return dispatchJobRepository.save(job);
        }

        // Select the first eligible rider
        Rider rider = availableRiders.get(0);

        log.info(
                "Selected rider {} with currentLoad={} and maxCapacity={}",
                rider.getId(),
                rider.getCurrentLoad(),
                rider.getMaxCapacity()
        );

        if (rider.getCurrentLoad() >= rider.getMaxCapacity()) {

            log.warn(
                    "Rider {} has reached maximum capacity",
                    rider.getId()
            );

            job.setStatus("WAITING_FOR_RIDER");
            job.setLastError(
                    "Selected rider has reached maximum capacity"
            );

            return dispatchJobRepository.save(job);
        }

        // Assign rider and increase current load
        rider.setCurrentLoad(rider.getCurrentLoad() + 1);

        if (rider.getCurrentLoad() >= rider.getMaxCapacity()) {
            rider.setAvailabilityStatus("BUSY");
        }

        riderRepository.save(rider);

        job.setRiderId(rider.getId());
        job.setStatus("ASSIGNED");
        job.setProcessedAt(LocalDateTime.now());
        job.setAttemptCount(job.getAttemptCount() + 1);
        job.setLastError(null);

        DispatchJob savedJob = dispatchJobRepository.save(job);

        log.info(
                "SUCCESS: Order {} assigned to rider {}",
                orderId,
                rider.getId()
        );

        return savedJob;
    }
}
