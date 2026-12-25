
package com.example.demo.tracking;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
public class EtaController {

    private final EtaCalculationService etaCalculationService;
    private final TrackingSseService trackingSseService;

    public EtaController(
            EtaCalculationService etaCalculationService,
            TrackingSseService trackingSseService) {
        this.etaCalculationService = etaCalculationService;
        this.trackingSseService = trackingSseService;
    }

    @GetMapping("/{orderId}/eta")
    public ResponseEntity<EtaResponse> getOrderEta(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                etaCalculationService.calculateEta(orderId)
        );
    }

    @GetMapping("/{orderId}/tracking")
    public ResponseEntity<EtaResponse> trackOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                etaCalculationService.calculateEta(orderId)
        );
    }

    @GetMapping(
            value = "/{orderId}/tracking/live",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public SseEmitter liveTracking(
            @PathVariable Long orderId) {

        return trackingSseService.subscribe(orderId);
    }
}
