
package com.example.demo.rider.dispatch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispatchRetrySchedulerTest {

    @Mock
    private DispatchJobRepository dispatchJobRepository;

    @Mock
    private DispatchAssignmentService dispatchAssignmentService;

    @InjectMocks
    private DispatchRetryScheduler dispatchRetryScheduler;

    @Test
    void shouldRetryWaitingDispatchJobs() {

        DispatchJob job1 = mock(DispatchJob.class);
        DispatchJob job2 = mock(DispatchJob.class);

        when(job1.getOrderId()).thenReturn(181L);
        when(job2.getOrderId()).thenReturn(182L);

        when(dispatchJobRepository
                .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER"))
                .thenReturn(List.of(job1, job2));

        dispatchRetryScheduler.retryWaitingJobs();

        verify(dispatchAssignmentService).assignRider(181L);
        verify(dispatchAssignmentService).assignRider(182L);
    }

    @Test
    void shouldContinueRetryingWhenOneJobFails() {

        DispatchJob job1 = mock(DispatchJob.class);
        DispatchJob job2 = mock(DispatchJob.class);

        when(job1.getOrderId()).thenReturn(181L);
        when(job2.getOrderId()).thenReturn(182L);

        when(dispatchJobRepository
                .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER"))
                .thenReturn(List.of(job1, job2));

        doThrow(new RuntimeException("Assignment failed"))
                .when(dispatchAssignmentService)
                .assignRider(181L);

        dispatchRetryScheduler.retryWaitingJobs();

        verify(dispatchAssignmentService).assignRider(181L);
        verify(dispatchAssignmentService).assignRider(182L);
    }

    @Test
    void shouldNotRetryWhenNoJobsAreWaiting() {

        when(dispatchJobRepository
                .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER"))
                .thenReturn(List.of());

        dispatchRetryScheduler.retryWaitingJobs();

        verifyNoInteractions(dispatchAssignmentService);
    }

    @Test
    void shouldNotRetrySameJobBeforeBackoffExpires() {

        DispatchJob job = mock(DispatchJob.class);

        when(job.getOrderId()).thenReturn(183L);

        when(dispatchJobRepository
                .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER"))
                .thenReturn(List.of(job));

        dispatchRetryScheduler.retryWaitingJobs();

        dispatchRetryScheduler.retryWaitingJobs();

        verify(dispatchAssignmentService, times(1))
                .assignRider(183L);
    }

    @Test
    void shouldApplyBackoffWhenAssignmentFails() {

        DispatchJob job = mock(DispatchJob.class);

        when(job.getOrderId()).thenReturn(184L);

        when(dispatchJobRepository
                .findByStatusOrderByCreatedAtAsc("WAITING_FOR_RIDER"))
                .thenReturn(List.of(job));

        doThrow(new RuntimeException("Assignment failed"))
                .when(dispatchAssignmentService)
                .assignRider(184L);

        dispatchRetryScheduler.retryWaitingJobs();

        dispatchRetryScheduler.retryWaitingJobs();

        verify(dispatchAssignmentService, times(1))
                .assignRider(184L);
    }
}
