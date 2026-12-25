package com.example.demo.rider.dispatch;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/riders/{riderId}/locations")
public class RiderLocationController {

    private final RiderLocationService riderLocationService;

    public RiderLocationController(
            RiderLocationService riderLocationService
    ) {
        this.riderLocationService = riderLocationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RiderLocation saveLocation(
            @PathVariable Long riderId,
            @Valid @RequestBody RiderLocationRequest request
    ) {
        return riderLocationService.saveLocation(riderId, request);
    }

    @GetMapping("/latest")
    public RiderLocation getLatestLocation(
            @PathVariable Long riderId
    ) {
        return riderLocationService.getLatestLocation(riderId);
    }

    @GetMapping("/history")
    public List<RiderLocation> getLocationHistory(
            @PathVariable Long riderId
    ) {
        return riderLocationService.getLocationHistory(riderId);
    }
}