
package com.example.demo.rider.dispatch;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DispatchQueueService {

    private final DispatchJobRepository dispatchJobRepository;

    public DispatchQueueService(DispatchJobRepository dispatchJobRepository) {
        this.dispatchJobRepository = dispatchJobRepository;
    }

    @Transactional
    public DispatchJob enqueueOrder(Long orderId) {

        return dispatchJobRepository.findByOrderId(orderId)
                .orElseGet(() -> {
                    DispatchJob job = new DispatchJob();
                    job.setOrderId(orderId);
                    job.setStatus("PENDING");
                    job.setAttemptCount(0);

                    return dispatchJobRepository.save(job);
                });
    }
}
