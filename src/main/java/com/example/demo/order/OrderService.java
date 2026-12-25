
package com.example.demo.order;

import com.example.demo.rider.dispatch.DispatchOutboxEvent;
import com.example.demo.rider.dispatch.DispatchOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final DispatchOutboxRepository dispatchOutboxRepository;

    public OrderService(
            OrderRepository orderRepository,
            DispatchOutboxRepository dispatchOutboxRepository
    ) {
        this.orderRepository = orderRepository;
        this.dispatchOutboxRepository = dispatchOutboxRepository;
    }

    @Transactional
    public FoodOrder createOrder(CreateOrderRequest request, Long userId) {
        return orderRepository.findByIdempotencyKey(request.idempotencyKey())
                .map(existingOrder -> {
                    if (!userId.equals(existingOrder.getOwnerUserId())) {
                        throw new IllegalStateException(
                                "Idempotency key already belongs to another order"
                        );
                    }
                    return existingOrder;
                })
                .orElseGet(() -> {
                    FoodOrder order = new FoodOrder();
                    order.setCustomerId(request.customerId());
                    order.setRestaurantId(request.restaurantId());
                    order.setTotal(request.total());
                    order.setIdempotencyKey(request.idempotencyKey());
                    order.setOwnerUserId(userId);
                    order.setStatus(OrderStatus.PENDING_PAYMENTS);
                    order.setCreatedAt(LocalDateTime.now());

                    return orderRepository.save(order);
                });
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> getAllOrders(Long userId, boolean isAdmin) {
        if (isAdmin) {
            return orderRepository.findAll();
        }

        return orderRepository.findAllByOwnerUserId(userId);
    }

    @Transactional(readOnly = true)
    public FoodOrder getOrderById(Long id, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return orderRepository.findById(id)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Order not found"));
        }

        return findOrderByOwner(id, userId);
    }

    @Transactional
    public void deleteOrder(Long id, Long userId, boolean isAdmin) {
        FoodOrder order = isAdmin
                ? orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"))
                : findOrderByOwner(id, userId);

        orderRepository.delete(order);
    }

    @Transactional
    public FoodOrder updateOrder(
            Long id,
            UpdateOrderRequest request,
            Long userId,
            boolean isAdmin
    ) {
        FoodOrder order = isAdmin
                ? orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"))
                : findOrderByOwner(id, userId);

        order.setCustomerId(request.customerId());
        order.setRestaurantId(request.restaurantId());
        order.setTotal(request.total());

        return orderRepository.save(order);
    }

    @Transactional
    public FoodOrder updateOrderStatus(
            Long id,
            UpdateOrderStatusRequest request,
            Long userId,
            boolean isAdmin
    ) {
        FoodOrder order = isAdmin
                ? orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"))
                : findOrderByOwner(id, userId);

        OrderStatus previousStatus = order.getStatus();

        if (previousStatus == OrderStatus.DELIVERED ||
                previousStatus == OrderStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cannot change status of a completed or cancelled order"
            );
        }

        boolean validTransition = switch (previousStatus) {
            case PENDING_PAYMENTS ->
                    request.status() == OrderStatus.PLACED ||
                            request.status() == OrderStatus.CANCELLED;

            case PLACED ->
                    request.status() == OrderStatus.ACCEPTED ||
                            request.status() == OrderStatus.CANCELLED;

            case ACCEPTED -> request.status() == OrderStatus.READY;

            case READY -> request.status() == OrderStatus.PICKED_UP;

            case PICKED_UP -> request.status() == OrderStatus.DELIVERED;

            default -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException("Invalid order status transition");
        }

        order.setStatus(request.status());

        FoodOrder savedOrder = orderRepository.save(order);

        if (previousStatus == OrderStatus.PENDING_PAYMENTS &&
                request.status() == OrderStatus.PLACED) {

            DispatchOutboxEvent event = new DispatchOutboxEvent();
            event.setOrderId(savedOrder.getId());
            event.setEventType("ORDER_PLACED");
            event.setStatus("PENDING");

            dispatchOutboxRepository.save(event);
        }

        return savedOrder;
    }

    private FoodOrder findOrderByOwner(Long id, Long userId) {
        return orderRepository.findByIdAndOwnerUserId(id, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));
    }
}
