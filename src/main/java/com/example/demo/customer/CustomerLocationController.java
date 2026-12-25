package com.example.demo.customer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
public class CustomerLocationController {

    private final CustomerLocationService customerLocationService;

    public CustomerLocationController(
            CustomerLocationService customerLocationService) {
        this.customerLocationService = customerLocationService;
    }

    @PutMapping("/{customerId}/location")
    public ResponseEntity<CustomerLocation> updateLocation(
            @PathVariable String customerId,
            @Valid @RequestBody CustomerLocationRequest request) {

        CustomerLocation location =
                customerLocationService.updateLocation(customerId, request);

        return ResponseEntity.status(HttpStatus.OK).body(location);
    }

    @GetMapping("/{customerId}/location")
    public ResponseEntity<CustomerLocation> getLatestLocation(
            @PathVariable String customerId) {

        return ResponseEntity.ok(
                customerLocationService.getLatestLocation(customerId));
    }
}