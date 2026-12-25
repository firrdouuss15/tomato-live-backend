
package com.example.demo.rider.dispatch;

import com.example.demo.tracking.EtaCalculationService;
import com.example.demo.tracking.EtaResponse;
import com.example.demo.tracking.TrackingSseService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;


import java.util.List;

@Service
public class RiderLocationService {

    private static final Logger log =
            LoggerFactory.getLogger(RiderLocationService.class);

    private final RiderRepository riderRepository;
    private final RiderLocationRepository riderLocationRepository;
    private final DispatchJobRepository dispatchJobRepository;
    private final EtaCalculationService etaCalculationService;
    private final TrackingSseService trackingSseService;

    public RiderLocationService(
            RiderRepository riderRepository,
            RiderLocationRepository riderLocationRepository,
            DispatchJobRepository dispatchJobRepository,
            EtaCalculationService etaCalculationService,
            TrackingSseService trackingSseService
    ) {
        this.riderRepository = riderRepository;
        this.riderLocationRepository = riderLocationRepository;
        this.dispatchJobRepository = dispatchJobRepository;
        this.etaCalculationService = etaCalculationService;
        this.trackingSseService = trackingSseService;
    }

    @Transactional
    public RiderLocation saveLocation(
            Long riderId,
            RiderLocationRequest request
    ) {
        Rider rider = riderRepository.findById(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rider not found: " + riderId
                        )
                );

        if (!rider.isEnabled()) {
            throw new IllegalArgumentException(
                    "Disabled rider cannot send location"
            );
        }

        RiderLocation location = new RiderLocation();
        location.setRiderId(riderId);
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());

        RiderLocation savedLocation =
                riderLocationRepository.save(location);

        List<Long> orderIds = dispatchJobRepository
                .findByRiderIdAndStatus(riderId, "ASSIGNED")
                .stream()
                .map(DispatchJob::getOrderId)
                .toList();

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        for (Long orderId : orderIds) {
                            try {
                                EtaResponse eta =
                                        etaCalculationService.calculateEta(orderId);

                                trackingSseService.sendEtaUpdate(
                                        orderId,
                                        eta
                                );

                            } catch (Exception exception) {
                                log.warn(
                                        "Unable to send ETA update for order {}: {}",
                                        orderId,
                                        exception.getMessage()
                                );
                            }
                        }
                    }
                }
        );

        return savedLocation;
    }

    @Transactional(readOnly = true)
    public RiderLocation getLatestLocation(Long riderId) {

        if (!riderRepository.existsById(riderId)) {
            throw new IllegalArgumentException(
                    "Rider not found: " + riderId
            );
        }

        return riderLocationRepository
                .findTopByRiderIdOrderByRecordedAtDesc(riderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No location found for rider: " + riderId
                        )
                );
    }

    @Transactional(readOnly = true)
    public List<RiderLocation> getLocationHistory(Long riderId) {

        if (!riderRepository.existsById(riderId)) {
            throw new IllegalArgumentException(
                    "Rider not found: " + riderId
            );
        }

        return riderLocationRepository
                .findByRiderIdOrderByRecordedAtDesc(riderId);
    }
}
