package com.example.demo.rider.dispatch;

import com.example.demo.tracking.EtaCalculationService;
import com.example.demo.tracking.TrackingSseService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RiderLocationServiceTest {

    @Mock
    private RiderRepository riderRepository;

    @Mock
    private RiderLocationRepository riderLocationRepository;

    @Mock
    private DispatchJobRepository dispatchJobRepository;

    @Mock
    private EtaCalculationService etaCalculationService;

    @Mock
    private TrackingSseService trackingSseService;

    @InjectMocks
    private RiderLocationService riderLocationService;

    @BeforeEach
    void setUp() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldSaveRiderLocation() {

        Rider rider = new Rider();
        rider.setEnabled(true);

        RiderLocationRequest request = new RiderLocationRequest();
        request.setLatitude(17.4000);
        request.setLongitude(78.5000);

        RiderLocation savedLocation = new RiderLocation();
        savedLocation.setRiderId(1L);
        savedLocation.setLatitude(17.4000);
        savedLocation.setLongitude(78.5000);

        when(riderRepository.findById(1L))
                .thenReturn(Optional.of(rider));

        when(riderLocationRepository.save(any(RiderLocation.class)))
                .thenReturn(savedLocation);

        when(dispatchJobRepository.findByRiderIdAndStatus(1L, "ASSIGNED"))
                .thenReturn(Collections.emptyList());

        RiderLocation result =
                riderLocationService.saveLocation(1L, request);

        assertNotNull(result);
        assertEquals(1L, result.getRiderId());

        verify(riderLocationRepository).save(any(RiderLocation.class));
        verify(dispatchJobRepository)
                .findByRiderIdAndStatus(1L, "ASSIGNED");
    }

    @Test
    void shouldThrowExceptionWhenRiderNotFound() {

        RiderLocationRequest request = new RiderLocationRequest();
        request.setLatitude(17.4000);
        request.setLongitude(78.5000);

        when(riderRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> riderLocationService.saveLocation(1L, request)
        );

        verify(riderLocationRepository, never())
                .save(any(RiderLocation.class));
    }

    @Test
    void shouldThrowExceptionWhenRiderIsDisabled() {

        Rider rider = new Rider();
        rider.setEnabled(false);

        RiderLocationRequest request = new RiderLocationRequest();
        request.setLatitude(17.4000);
        request.setLongitude(78.5000);

        when(riderRepository.findById(1L))
                .thenReturn(Optional.of(rider));

        assertThrows(
                IllegalArgumentException.class,
                () -> riderLocationService.saveLocation(1L, request)
        );

        verify(riderLocationRepository, never())
                .save(any(RiderLocation.class));
    }
}