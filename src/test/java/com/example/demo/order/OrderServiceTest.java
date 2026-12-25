package com.example.demo.order;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    private final Long userId = 1L;

    @Test
    void getOrderById_ShouldReturnOrder_WhenOrderExists() {

        FoodOrder order = new FoodOrder();
        order.setCustomerId("C101");
        order.setRestaurantId("R201");
        order.setOwnerUserId(userId);

        when(orderRepository.findByIdAndOwnerUserId(1L, userId))
                .thenReturn(Optional.of(order));

        FoodOrder result = orderService.getOrderById(1L, userId, false);

        assertNotNull(result);
        assertEquals("C101", result.getCustomerId());

        verify(orderRepository).findByIdAndOwnerUserId(1L, userId);
    }

    @Test
    void getOrderById_ShouldThrowException_WhenOrderDoesNotExist() {

        when(orderRepository.findByIdAndOwnerUserId(999L, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getOrderById(999L, userId, false)
        );
    }

    @Test
    void getAllOrders_ShouldReturnOrdersOwnedByUser() {

        FoodOrder order = new FoodOrder();
        order.setCustomerId("C101");
        order.setOwnerUserId(userId);

        when(orderRepository.findAllByOwnerUserId(userId))
                .thenReturn(List.of(order));

        List<FoodOrder> result = orderService.getAllOrders(userId, false);

        assertEquals(1, result.size());
        assertEquals("C101", result.get(0).getCustomerId());

        verify(orderRepository).findAllByOwnerUserId(userId);
    }

    @Test
    void getAllOrders_ShouldReturnAllOrders_WhenUserIsAdmin() {

        when(orderRepository.findAll()).thenReturn(List.of(new FoodOrder()));

        List<FoodOrder> result = orderService.getAllOrders(userId, true);

        assertEquals(1, result.size());

        verify(orderRepository).findAll();
    }

    @Test
    void createOrder_ShouldReturnExistingOrder_WhenIdempotencyKeyExists() {

        CreateOrderRequest request = new CreateOrderRequest(
                "C101",
                "R201",
                new BigDecimal("450.00"),
                "IDEM-TEST-001"
        );

        FoodOrder existingOrder = new FoodOrder();
        existingOrder.setCustomerId("C101");
        existingOrder.setOwnerUserId(userId);
        existingOrder.setIdempotencyKey("IDEM-TEST-001");

        when(orderRepository.findByIdempotencyKey("IDEM-TEST-001"))
                .thenReturn(Optional.of(existingOrder));

        FoodOrder result = orderService.createOrder(request, userId);

        assertNotNull(result);
        assertEquals("IDEM-TEST-001", result.getIdempotencyKey());

        verify(orderRepository, never()).save(any(FoodOrder.class));
    }

    @Test
    void createOrder_ShouldRejectIdempotencyKeyOwnedByAnotherUser() {

        CreateOrderRequest request = new CreateOrderRequest(
                "C101",
                "R201",
                new BigDecimal("450.00"),
                "IDEM-TEST-002"
        );

        FoodOrder existingOrder = new FoodOrder();
        existingOrder.setOwnerUserId(2L);

        when(orderRepository.findByIdempotencyKey("IDEM-TEST-002"))
                .thenReturn(Optional.of(existingOrder));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.createOrder(request, userId)
        );

        verify(orderRepository, never()).save(any(FoodOrder.class));
    }

    @Test
    void createOrder_ShouldSaveNewOrder_WhenIdempotencyKeyDoesNotExist() {

        CreateOrderRequest request = new CreateOrderRequest(
                "C102",
                "R202",
                new BigDecimal("650.00"),
                "IDEM-NEW-001"
        );

        when(orderRepository.findByIdempotencyKey("IDEM-NEW-001"))
                .thenReturn(Optional.empty());

        when(orderRepository.save(any(FoodOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FoodOrder result = orderService.createOrder(request, userId);

        assertNotNull(result);
        assertEquals("C102", result.getCustomerId());
        assertEquals(userId, result.getOwnerUserId());
        assertEquals("IDEM-NEW-001", result.getIdempotencyKey());
        assertEquals(OrderStatus.PENDING_PAYMENTS, result.getStatus());

        verify(orderRepository).save(any(FoodOrder.class));
    }

    @Test
    void updateOrderStatus_ShouldUpdateStatus_WhenTransitionIsValid() {

        FoodOrder order = new FoodOrder();
        order.setStatus(OrderStatus.PLACED);
        order.setOwnerUserId(userId);

        UpdateOrderStatusRequest request =
                new UpdateOrderStatusRequest(OrderStatus.ACCEPTED);

        when(orderRepository.findByIdAndOwnerUserId(1L, userId))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(FoodOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FoodOrder result =
                orderService.updateOrderStatus(1L, request, userId, false);

        assertEquals(OrderStatus.ACCEPTED, result.getStatus());

        verify(orderRepository).save(order);
    }

    @Test
    void updateOrderStatus_ShouldRejectInvalidTransition() {

        FoodOrder order = new FoodOrder();
        order.setStatus(OrderStatus.ACCEPTED);
        order.setOwnerUserId(userId);

        UpdateOrderStatusRequest request =
                new UpdateOrderStatusRequest(OrderStatus.DELIVERED);

        when(orderRepository.findByIdAndOwnerUserId(1L, userId))
                .thenReturn(Optional.of(order));

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(1L, request, userId, false)
        );

        verify(orderRepository, never()).save(any(FoodOrder.class));
    }

    @Test
    void deleteOrder_ShouldDeleteOrder_WhenOrderExists() {

        FoodOrder order = new FoodOrder();
        order.setCustomerId("C101");
        order.setOwnerUserId(userId);

        when(orderRepository.findByIdAndOwnerUserId(1L, userId))
                .thenReturn(Optional.of(order));

        orderService.deleteOrder(1L, userId, false);

        verify(orderRepository).delete(order);
    }

    @Test
    void updateOrder_ShouldUpdateOrder_WhenOrderExists() {

        FoodOrder order = new FoodOrder();
        order.setCustomerId("C101");
        order.setRestaurantId("R201");
        order.setTotal(new BigDecimal("450.00"));
        order.setOwnerUserId(userId);

        UpdateOrderRequest request = new UpdateOrderRequest(
                "C102",
                "R202",
                new BigDecimal("900.00")
        );

        when(orderRepository.findByIdAndOwnerUserId(1L, userId))
                .thenReturn(Optional.of(order));

        when(orderRepository.save(any(FoodOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FoodOrder result = orderService.updateOrder(1L, request, userId, false);

        assertEquals("C102", result.getCustomerId());
        assertEquals("R202", result.getRestaurantId());
        assertEquals(new BigDecimal("900.00"), result.getTotal());

        verify(orderRepository).save(order);
    }

    @Test
    void updateOrder_ShouldThrowException_WhenOrderDoesNotExist() {

        UpdateOrderRequest request = new UpdateOrderRequest(
                "C102",
                "R202",
                new BigDecimal("900.00")
        );

        when(orderRepository.findByIdAndOwnerUserId(999L, userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.updateOrder(999L, request, userId, false)
        );

        verify(orderRepository, never()).save(any(FoodOrder.class));
    }
}