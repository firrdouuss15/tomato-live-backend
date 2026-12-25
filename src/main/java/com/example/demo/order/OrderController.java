
package com.example.demo.order;

import java.util.List;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    private Long getUserId(JwtAuthenticationToken authentication) {
        Number userId = authentication.getToken().getClaim("userId");
        return userId.longValue();
    }

    private boolean isAdmin(JwtAuthenticationToken authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    @PostMapping
    public FoodOrder createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            JwtAuthenticationToken authentication) {

        return orderService.createOrder(
                request,
                getUserId(authentication)
        );
    }

    @GetMapping
    public List<FoodOrder> getAllOrders(
            JwtAuthenticationToken authentication) {

        return orderService.getAllOrders(
                getUserId(authentication),
                isAdmin(authentication)
        );
    }

    @GetMapping("/{id}")
    public FoodOrder getOrderById(
            @PathVariable Long id,
            JwtAuthenticationToken authentication) {

        return orderService.getOrderById(
                id,
                getUserId(authentication),
                isAdmin(authentication)
        );
    }

    @DeleteMapping("/{id}")
    public String deleteOrder(
            @PathVariable Long id,
            JwtAuthenticationToken authentication) {

        orderService.deleteOrder(
                id,
                getUserId(authentication),
                isAdmin(authentication)
        );

        return "Order deleted successfully";
    }

    @PutMapping("/{id}")
    public FoodOrder updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderRequest request,
            JwtAuthenticationToken authentication) {

        return orderService.updateOrder(
                id,
                request,
                getUserId(authentication),
                isAdmin(authentication)
        );
    }

    @PatchMapping("/{id}/status")
    public FoodOrder updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            JwtAuthenticationToken authentication) {

        return orderService.updateOrderStatus(
                id,
                request,
                getUserId(authentication),
                isAdmin(authentication)
        );
    }
}
