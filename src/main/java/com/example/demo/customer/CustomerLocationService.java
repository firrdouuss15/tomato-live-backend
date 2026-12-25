package com.example.demo.customer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerLocationService {

    private final CustomerLocationRepository customerLocationRepository;

    public CustomerLocationService(
            CustomerLocationRepository customerLocationRepository) {
        this.customerLocationRepository = customerLocationRepository;
    }

    @Transactional
    public CustomerLocation updateLocation(
            String customerId,
            CustomerLocationRequest request) {

        CustomerLocation location = customerLocationRepository
                .findByCustomerId(customerId)
                .orElseGet(CustomerLocation::new);

        location.setCustomerId(customerId);
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());

        return customerLocationRepository.save(location);
    }

    public CustomerLocation getLatestLocation(String customerId) {

        return customerLocationRepository.findByCustomerId(customerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Location not found for customer: " + customerId));
    }
}