
package com.example.demo.rider.dispatch;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class DispatchConcurrencyIntegrationTest {

    @Autowired
    private DispatchAssignmentService dispatchAssignmentService;

    @Autowired
    private DispatchJobRepository dispatchJobRepository;

    @Autowired
    private RiderRepository riderRepository;

    @Test
    void shouldNotAssignSameOrderToTwoRiders() throws Exception {

        long orderId = System.currentTimeMillis();
        String uniqueCode = "CONC-" + orderId;

        Rider rider = new Rider();
        rider.setRiderCode(uniqueCode);
        rider.setName("Concurrency Test Rider");
        rider.setPhoneNumber("9" + String.valueOf(orderId).substring(3));
        rider.setAvailabilityStatus("AVAILABLE");
        rider.setMaxCapacity(3);
        rider.setCurrentLoad(0);
        rider.setEnabled(true);

        rider = riderRepository.saveAndFlush(rider);

        Long riderId = rider.getId();

        DispatchJob job = new DispatchJob();
        job.setOrderId(orderId);
        job.setStatus("PENDING");
        job.setAttemptCount(0);

        dispatchJobRepository.saveAndFlush(job);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<DispatchJob> request1 = executor.submit(() -> {
                ready.countDown();
                start.await();
                return dispatchAssignmentService.assignRider(orderId);
            });

            Future<DispatchJob> request2 = executor.submit(() -> {
                ready.countDown();
                start.await();
                return dispatchAssignmentService.assignRider(orderId);
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both requests should be ready"
            );

            start.countDown();

            DispatchJob result1 = request1.get(20, TimeUnit.SECONDS);
            DispatchJob result2 = request2.get(20, TimeUnit.SECONDS);

            assertEquals(riderId, result1.getRiderId());
            assertEquals(riderId, result2.getRiderId());

            assertEquals("ASSIGNED", result1.getStatus());
            assertEquals("ASSIGNED", result2.getStatus());

            DispatchJob savedJob =
                    dispatchJobRepository.findByOrderId(orderId)
                            .orElseThrow();

            Rider savedRider =
                    riderRepository.findById(riderId)
                            .orElseThrow();

            assertEquals(riderId, savedJob.getRiderId());
            assertEquals("ASSIGNED", savedJob.getStatus());

            // Only one assignment should increase the rider load.
            assertEquals(1, savedRider.getCurrentLoad());

        } finally {
            start.countDown();
            executor.shutdownNow();

            dispatchJobRepository.findByOrderId(orderId)
                    .ifPresent(dispatchJobRepository::delete);

            riderRepository.findById(riderId)
                    .ifPresent(riderRepository::delete);
        }
    }

    @Test
    void shouldNotExceedRiderCapacityDuringConcurrentDispatch() throws Exception {

        long baseOrderId = System.currentTimeMillis();

        Rider rider = new Rider();
        rider.setRiderCode("CAP-" + baseOrderId);
        rider.setName("Capacity Test Rider");
        rider.setPhoneNumber("8" + String.valueOf(baseOrderId).substring(3));
        rider.setAvailabilityStatus("AVAILABLE");
        rider.setMaxCapacity(1);
        rider.setCurrentLoad(0);
        rider.setEnabled(true);

        rider = riderRepository.saveAndFlush(rider);
        Long riderId = rider.getId();

        DispatchJob job1 = new DispatchJob();
        job1.setOrderId(baseOrderId);
        job1.setStatus("PENDING");
        job1.setAttemptCount(0);

        DispatchJob job2 = new DispatchJob();
        job2.setOrderId(baseOrderId + 1);
        job2.setStatus("PENDING");
        job2.setAttemptCount(0);

        dispatchJobRepository.saveAndFlush(job1);
        dispatchJobRepository.saveAndFlush(job2);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<DispatchJob> request1 = executor.submit(() -> {
                ready.countDown();
                start.await();
                return dispatchAssignmentService.assignRider(baseOrderId);
            });

            Future<DispatchJob> request2 = executor.submit(() -> {
                ready.countDown();
                start.await();
                return dispatchAssignmentService.assignRider(baseOrderId + 1);
            });

            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();

            DispatchJob result1 = request1.get(20, TimeUnit.SECONDS);
            DispatchJob result2 = request2.get(20, TimeUnit.SECONDS);

            long assignedCount = List.of(result1, result2).stream()
                    .filter(job -> "ASSIGNED".equals(job.getStatus()))
                    .count();

            long waitingCount = List.of(result1, result2).stream()
                    .filter(job -> "WAITING_FOR_RIDER".equals(job.getStatus()))
                    .count();

            assertEquals(1, assignedCount);
            assertEquals(1, waitingCount);

            Rider savedRider = riderRepository.findById(riderId)
                    .orElseThrow();

            assertEquals(1, savedRider.getCurrentLoad());
            assertEquals(1, savedRider.getMaxCapacity());

        } finally {
            start.countDown();
            executor.shutdownNow();

            dispatchJobRepository.findByOrderId(baseOrderId)
                    .ifPresent(dispatchJobRepository::delete);

            dispatchJobRepository.findByOrderId(baseOrderId + 1)
                    .ifPresent(dispatchJobRepository::delete);

            riderRepository.findById(riderId)
                    .ifPresent(riderRepository::delete);
        }
    }

}
