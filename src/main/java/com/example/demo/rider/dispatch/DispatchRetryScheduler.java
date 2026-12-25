
package com.example.demo.rider.dispatch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DispatchRetryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(DispatchRetryScheduler.class);

    private static final long BASE_DELAY_SECONDS = 10;
    private static final long MAX_DELAY_SECONDS = 300;

    private final DispatchJobRepository dispatchJobRepository;
    private final DispatchAssignmentService dispatchAssignmentService;

    private final ConcurrentMap<Long, Long> nextRetryTime =
            new ConcurrentHashMap<>();

    public DispatchRetryScheduler(
            DispatchJobRepository dispatchJobRepository,
            DispatchAssignmentService dispatchAssignmentService
    ) {
        this.dispatchJobRepository = dispatchJobRepository;
        this.dispatchAssignmentService = dispatchAssignmentService;
    }

    @Scheduled(fixedDelay = 10000)
    public void retryWaitingJobs() {

        List<DispatchJob> waitingJobs =
                dispatchJobRepository
                        .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER");

        Set<Long> waitingOrderIds = new HashSet<>();

        long currentTime = System.currentTimeMillis();

        for (DispatchJob job : waitingJobs) {

            Long orderId = job.getOrderId();
            waitingOrderIds.add(orderId);

            Long nextAttempt =
                    nextRetryTime.get(orderId);

            if (nextAttempt != null && currentTime < nextAttempt) {
                continue;
            }

            try {
                dispatchAssignmentService.assignRider(orderId);

                int attempts = job.getAttemptCount();

                int exponent = Math.min(attempts, 5);

                long delaySeconds = Math.min(
                        BASE_DELAY_SECONDS * (1L << exponent),
                        MAX_DELAY_SECONDS
                );

                nextRetryTime.put(
                        orderId,
                        System.currentTimeMillis() + delaySeconds * 1000
                );

                log.info(
                        "Retried dispatch for order {}. Next retry in {} seconds",
                        orderId,
                        delaySeconds
                );

            } catch (Exception exception) {

                nextRetryTime.put(
                        orderId,
                        System.currentTimeMillis() + MAX_DELAY_SECONDS * 1000
                );

                log.error(
                        "Retry failed for order {}: {}",
                        orderId,
                        exception.getMessage()
                );
            }
        }

        nextRetryTime.keySet().removeIf(
                orderId -> !waitingOrderIds.contains(orderId)
        );
    }
}
