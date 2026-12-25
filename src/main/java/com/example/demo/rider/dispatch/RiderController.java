
package com.example.demo.rider.dispatch;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/admin/riders")
public class RiderController {

    private final RiderService riderService;

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
    }

    @PostMapping
    public ResponseEntity<Rider> createRider(
            @RequestBody Rider rider
    ) {
        Rider createdRider = riderService.createRider(rider);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdRider);
    }

    @GetMapping
    public ResponseEntity<List<Rider>> getAllRiders() {
        return ResponseEntity.ok(riderService.getAllRiders());
    }

    @GetMapping("/{riderId}")
    public ResponseEntity<Rider> getRiderById(
            @PathVariable Long riderId
    ) {
        return ResponseEntity.ok(
                riderService.getRiderById(riderId)
        );
    }
    @PatchMapping("/{riderId}/availability")
    public ResponseEntity<Rider> updateAvailability(
            @PathVariable Long riderId,
            @RequestParam String status
    ) {
        return ResponseEntity.ok(
                riderService.updateAvailability(riderId, status)
        );
    }
}
