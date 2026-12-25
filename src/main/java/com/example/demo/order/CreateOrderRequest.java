package com.example.demo.order;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;

public record CreateOrderRequest(

        @NotBlank
        String customerId,

        @NotBlank
        String restaurantId,

        @NotNull
        @DecimalMin("0.01")
        BigDecimal total,

        @NotBlank
        String idempotencyKey

) {
}