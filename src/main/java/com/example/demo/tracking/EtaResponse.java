package com.example.demo.tracking;

public class EtaResponse {

    private Long orderId;
    private Long riderId;
    private Double distanceToRestaurantKm;
    private Double distanceToCustomerKm;
    private Double totalDistanceKm;
    private Integer estimatedMinutes;
    private String status;

    public EtaResponse(
            Long orderId,
            Long riderId,
            Double distanceToRestaurantKm,
            Double distanceToCustomerKm,
            Double totalDistanceKm,
            Integer estimatedMinutes,
            String status) {

        this.orderId = orderId;
        this.riderId = riderId;
        this.distanceToRestaurantKm = distanceToRestaurantKm;
        this.distanceToCustomerKm = distanceToCustomerKm;
        this.totalDistanceKm = totalDistanceKm;
        this.estimatedMinutes = estimatedMinutes;
        this.status = status;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getRiderId() {
        return riderId;
    }

    public Double getDistanceToRestaurantKm() {
        return distanceToRestaurantKm;
    }

    public Double getDistanceToCustomerKm() {
        return distanceToCustomerKm;
    }

    public Double getTotalDistanceKm() {
        return totalDistanceKm;
    }

    public Integer getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public String getStatus() {
        return status;
    }
}