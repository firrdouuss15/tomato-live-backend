
package com.example.demo.rider.dispatch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DispatchAssignmentService {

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
            return job;
        }

        // Lock eligible riders and check their capacity
        List<Rider> availableRiders =
                riderRepository.findAvailableRidersForUpdate();

        if (availableRiders.isEmpty()) {
            job.setStatus("WAITING_FOR_RIDER");
            job.setAttemptCount(job.getAttemptCount() + 1);
            job.setLastError("No available rider with sufficient capacity");

            return dispatchJobRepository.save(job);
        }

        // Select the first eligible rider
        Rider rider = availableRiders.get(0);

        if (rider.getCurrentLoad() >= rider.getMaxCapacity()) {
            job.setStatus("WAITING_FOR_RIDER");
            job.setLastError("Selected rider has reached maximum capacity");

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

        return dispatchJobRepository.save(job);
    }
}
