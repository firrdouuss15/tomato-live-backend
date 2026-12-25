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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EtaCalculationService {

    private static final double AVERAGE_SPEED_KMPH = 25.0;

    private final DispatchJobRepository dispatchJobRepository;
    private final OrderRepository orderRepository;
    private final RiderLocationRepository riderLocationRepository;
    private final RestaurantRepository restaurantRepository;
    private final CustomerLocationRepository customerLocationRepository;

    public EtaCalculationService(
            DispatchJobRepository dispatchJobRepository,
            OrderRepository orderRepository,
            RiderLocationRepository riderLocationRepository,
            RestaurantRepository restaurantRepository,
            CustomerLocationRepository customerLocationRepository) {

        this.dispatchJobRepository = dispatchJobRepository;
        this.orderRepository = orderRepository;
        this.riderLocationRepository = riderLocationRepository;
        this.restaurantRepository = restaurantRepository;
        this.customerLocationRepository = customerLocationRepository;
    }

    @Transactional(readOnly = true)
    public EtaResponse calculateEta(Long orderId) {

        DispatchJob dispatchJob = dispatchJobRepository
                .findByOrderId(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Dispatch job not found for order: " + orderId));

        if (dispatchJob.getRiderId() == null) {
            throw new IllegalStateException(
                    "No rider assigned to order: " + orderId);
        }

        FoodOrder order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Order not found: " + orderId));

        RiderLocation riderLocation = riderLocationRepository
                .findTopByRiderIdOrderByRecordedAtDesc(dispatchJob.getRiderId())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Rider location not available"));

        Restaurant restaurant = restaurantRepository
                .findByRestaurantCode(order.getRestaurantId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Restaurant not found: " + order.getRestaurantId()));

        CustomerLocation customerLocation = customerLocationRepository
                .findByCustomerId(order.getCustomerId())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Customer location not available"));

        double distanceToRestaurant = calculateDistance(
                riderLocation.getLatitude(),
                riderLocation.getLongitude(),
                restaurant.getLatitude(),
                restaurant.getLongitude()
        );

        double distanceToCustomer = calculateDistance(
                restaurant.getLatitude(),
                restaurant.getLongitude(),
                customerLocation.getLatitude(),
                customerLocation.getLongitude()
        );

        double totalDistance =
                distanceToRestaurant + distanceToCustomer;

        int estimatedMinutes = (int) Math.ceil(
                (totalDistance / AVERAGE_SPEED_KMPH) * 60
        );

        return new EtaResponse(
                orderId,
                dispatchJob.getRiderId(),
                round(distanceToRestaurant),
                round(distanceToCustomer),
                round(totalDistance),
                estimatedMinutes,
                dispatchJob.getStatus()
        );
    }

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double earthRadiusKm = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2)
                * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return earthRadiusKm * c;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}