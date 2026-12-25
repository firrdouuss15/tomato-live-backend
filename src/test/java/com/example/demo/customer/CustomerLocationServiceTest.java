package com.example.demo.customer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerLocationServiceTest {

    @Mock
    private CustomerLocationRepository customerLocationRepository;

    @InjectMocks
    private CustomerLocationService customerLocationService;

    @Test
    void updateLocationShouldSaveCustomerLocation() {

        CustomerLocationRequest request = new CustomerLocationRequest();
        request.setLatitude(17.3850);
        request.setLongitude(78.4867);

        when(customerLocationRepository.findByCustomerId("C101"))
                .thenReturn(Optional.empty());

        when(customerLocationRepository.save(any(CustomerLocation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerLocation result =
                customerLocationService.updateLocation("C101", request);

        assertEquals("C101", result.getCustomerId());
        assertEquals(17.3850, result.getLatitude());
        assertEquals(78.4867, result.getLongitude());

        verify(customerLocationRepository).save(any(CustomerLocation.class));
    }

    @Test
    void updateLocationShouldUpdateExistingLocation() {

        CustomerLocation existing = new CustomerLocation();
        existing.setCustomerId("C101");
        existing.setLatitude(17.0);
        existing.setLongitude(78.0);

        CustomerLocationRequest request = new CustomerLocationRequest();
        request.setLatitude(17.3850);
        request.setLongitude(78.4867);

        when(customerLocationRepository.findByCustomerId("C101"))
                .thenReturn(Optional.of(existing));

        when(customerLocationRepository.save(any(CustomerLocation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerLocation result =
                customerLocationService.updateLocation("C101", request);

        assertEquals(17.3850, result.getLatitude());
        assertEquals(78.4867, result.getLongitude());

        verify(customerLocationRepository).save(existing);
    }

    @Test
    void getLatestLocationShouldReturnLocation() {

        CustomerLocation location = new CustomerLocation();
        location.setCustomerId("C101");
        location.setLatitude(17.3850);
        location.setLongitude(78.4867);

        when(customerLocationRepository.findByCustomerId("C101"))
                .thenReturn(Optional.of(location));

        CustomerLocation result =
                customerLocationService.getLatestLocation("C101");

        assertEquals("C101", result.getCustomerId());
        assertEquals(17.3850, result.getLatitude());
    }

    @Test
    void getLatestLocationShouldThrowWhenLocationNotFound() {

        when(customerLocationRepository.findByCustomerId("C101"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> customerLocationService.getLatestLocation("C101")
        );
    }
}