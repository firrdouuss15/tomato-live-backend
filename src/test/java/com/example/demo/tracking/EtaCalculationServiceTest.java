package com.example.demo.tracking;

import com.example.demo.customer.CustomerLocation;
import com.example.demo.customer.CustomerLocationRepository;
import com.example.demo.order.FoodOrder;
import com.example.demo.order.OrderRepository;
import com.example.demo.restaurant.Restaurant;
import com.example.demo.restaurant.RestaurantRepository;
import com.example.demo.rider.dispatch.DispatchJob;
import com.example.demo.rider.dispatch.DispatchJobRepository;
import com.example.demo.rider.dispatch.RiderLocation;
import com.example.demo.rider.dispatch.RiderLocationRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EtaCalculationServiceTest {

    @Mock
    private DispatchJobRepository dispatchJobRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RiderLocationRepository riderLocationRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private CustomerLocationRepository customerLocationRepository;

    @InjectMocks
    private EtaCalculationService etaCalculationService;

    @Test
    void calculateEtaShouldReturnEstimatedTime() {

        DispatchJob job = new DispatchJob();
        job.setOrderId(181L);
        job.setRiderId(1L);
        job.setStatus("ASSIGNED");

        FoodOrder order = new FoodOrder();
        order.setRestaurantId("REST001");
        order.setCustomerId("C101");

        RiderLocation riderLocation = new RiderLocation();
        riderLocation.setLatitude(17.3850);
        riderLocation.setLongitude(78.4867);

        Restaurant restaurant = new Restaurant();
        restaurant.setLatitude(17.3850);
        restaurant.setLongitude(78.4867);

        CustomerLocation customerLocation = new CustomerLocation();
        customerLocation.setCustomerId("C101");
        customerLocation.setLatitude(17.3850);
        customerLocation.setLongitude(78.4867);

        when(dispatchJobRepository.findByOrderId(181L))
                .thenReturn(Optional.of(job));

        when(orderRepository.findById(181L))
                .thenReturn(Optional.of(order));

        when(riderLocationRepository
                .findTopByRiderIdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.of(riderLocation));

        when(restaurantRepository.findByRestaurantCode("REST001"))
                .thenReturn(Optional.of(restaurant));

        when(customerLocationRepository.findByCustomerId("C101"))
                .thenReturn(Optional.of(customerLocation));

        EtaResponse response =
                etaCalculationService.calculateEta(181L);

        assertEquals(181L, response.getOrderId());
        assertEquals(1L, response.getRiderId());
        assertEquals(0.0, response.getTotalDistanceKm());
        assertEquals(0, response.getEstimatedMinutes());
        assertEquals("ASSIGNED", response.getStatus());
    }

    @Test
    void calculateEtaShouldThrowWhenDispatchJobNotFound() {

        when(dispatchJobRepository.findByOrderId(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> etaCalculationService.calculateEta(999L)
        );
    }

    @Test
    void calculateEtaShouldThrowWhenRiderNotAssigned() {

        DispatchJob job = new DispatchJob();
        job.setOrderId(181L);

        when(dispatchJobRepository.findByOrderId(181L))
                .thenReturn(Optional.of(job));

        assertThrows(
                IllegalStateException.class,
                () -> etaCalculationService.calculateEta(181L)
        );
    }
}