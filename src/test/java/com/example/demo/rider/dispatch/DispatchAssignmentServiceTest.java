
package com.example.demo.rider.dispatch;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DispatchAssignmentServiceTest {

    @Mock
    private DispatchJobRepository dispatchJobRepository;

    @Mock
    private RiderRepository riderRepository;

    @InjectMocks
    private DispatchAssignmentService dispatchAssignmentService;

    private DispatchJob assignedJob;

    @BeforeEach
    void setUp() {
        assignedJob = new DispatchJob();
        assignedJob.setOrderId(181L);
        assignedJob.setRiderId(1L);
        assignedJob.setStatus("ASSIGNED");
        assignedJob.setAttemptCount(1);
    }

    @Test
    void shouldNotAssignAnotherRiderWhenOrderIsAlreadyAssigned() {

        when(dispatchJobRepository.findByOrderIdForUpdate(181L))
                .thenReturn(Optional.of(assignedJob));

        DispatchJob result =
                dispatchAssignmentService.assignRider(181L);

        assertSame(assignedJob, result);
        assertEquals(1L, result.getRiderId());
        assertEquals("ASSIGNED", result.getStatus());
        assertEquals(1, result.getAttemptCount());

        verifyNoInteractions(riderRepository);
        verify(dispatchJobRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenDispatchJobDoesNotExist() {

        when(dispatchJobRepository.findByOrderIdForUpdate(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> dispatchAssignmentService.assignRider(999L)
        );

        verifyNoInteractions(riderRepository);
    }

    @Test
    void shouldAssignAvailableRiderSuccessfully() {

        DispatchJob job = new DispatchJob();
        job.setOrderId(182L);
        job.setStatus("PENDING");
        job.setAttemptCount(0);

        Rider rider = mock(Rider.class);

        when(rider.getId()).thenReturn(2L);
        when(rider.getCurrentLoad()).thenReturn(0);
        when(rider.getMaxCapacity()).thenReturn(3);

        when(dispatchJobRepository.findByOrderIdForUpdate(182L))
                .thenReturn(Optional.of(job));

        when(riderRepository.findAvailableRidersForUpdate())
                .thenReturn(List.of(rider));

        when(dispatchJobRepository.save(any(DispatchJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DispatchJob result =
                dispatchAssignmentService.assignRider(182L);

        assertEquals(2L, result.getRiderId());
        assertEquals("ASSIGNED", result.getStatus());
        assertEquals(1, result.getAttemptCount());

        verify(rider).setCurrentLoad(1);
        verify(riderRepository).save(rider);
        verify(dispatchJobRepository).save(job);
    }

    @Test
    void shouldKeepOrderWaitingWhenNoRiderIsAvailable() {

        DispatchJob job = new DispatchJob();
        job.setOrderId(183L);
        job.setStatus("PENDING");
        job.setAttemptCount(0);

        when(dispatchJobRepository.findByOrderIdForUpdate(183L))
                .thenReturn(Optional.of(job));

        when(riderRepository.findAvailableRidersForUpdate())
                .thenReturn(List.of());

        when(dispatchJobRepository.save(any(DispatchJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DispatchJob result =
                dispatchAssignmentService.assignRider(183L);

        assertEquals("WAITING_FOR_RIDER", result.getStatus());
        assertNull(result.getRiderId());
        assertEquals(1, result.getAttemptCount());
        assertEquals(
                "No available rider with sufficient capacity",
                result.getLastError()
        );

        verify(riderRepository, never()).save(any());
        verify(dispatchJobRepository).save(job);
    }

    @Test
    void shouldNotExceedRiderMaximumCapacity() {

        DispatchJob job = new DispatchJob();
        job.setOrderId(184L);
        job.setStatus("PENDING");
        job.setAttemptCount(0);

        Rider rider = mock(Rider.class);

        when(rider.getCurrentLoad()).thenReturn(3);
        when(rider.getMaxCapacity()).thenReturn(3);

        when(dispatchJobRepository.findByOrderIdForUpdate(184L))
                .thenReturn(Optional.of(job));

        when(riderRepository.findAvailableRidersForUpdate())
                .thenReturn(List.of(rider));

        when(dispatchJobRepository.save(any(DispatchJob.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DispatchJob result =
                dispatchAssignmentService.assignRider(184L);

        assertEquals("WAITING_FOR_RIDER", result.getStatus());
        assertNull(result.getRiderId());

        verify(riderRepository, never()).save(any());
    }
}
