
package com.example.demo.order;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.rabbitmq.listener.direct.auto-startup=false"
})
@Transactional
class OrderIntegrationTest {

    @Autowired
    private OrderService orderService;

    private final Long USER_ID = 9001L;
    private final Long OTHER_USER_ID = 9002L;

    private CreateOrderRequest createRequest(String customerId) {
        return new CreateOrderRequest(
                customerId,
                "R901",
                new BigDecimal("500.00"),
                "INTEGRATION-" + UUID.randomUUID()
        );
    }

    @Test
    void createOrder_ShouldSaveOrderInDatabase() {

        CreateOrderRequest request = createRequest("C901");

        FoodOrder savedOrder =
                orderService.createOrder(request, USER_ID);

        assertNotNull(savedOrder.getId());
        assertEquals("C901", savedOrder.getCustomerId());
        assertEquals(USER_ID, savedOrder.getOwnerUserId());
        assertEquals(OrderStatus.PENDING_PAYMENTS, savedOrder.getStatus());
    }

    @Test
    void getOrderById_ShouldReturnSavedOrderFromDatabase() {

        CreateOrderRequest request = createRequest("C902");

        FoodOrder createdOrder =
                orderService.createOrder(request, USER_ID);

        FoodOrder result =
                orderService.getOrderById(
                        createdOrder.getId(), USER_ID, false);

        assertNotNull(result);
        assertEquals("C902", result.getCustomerId());
        assertEquals(USER_ID, result.getOwnerUserId());
    }

    @Test
    void getAllOrders_ShouldReturnOnlyCurrentUserOrders() {

        FoodOrder firstOrder =
                orderService.createOrder(createRequest("C903"), USER_ID);

        orderService.createOrder(createRequest("C904"), OTHER_USER_ID);

        List<FoodOrder> orders =
                orderService.getAllOrders(USER_ID, false);

        assertFalse(orders.isEmpty());

        assertTrue(orders.stream().allMatch(
                order -> USER_ID.equals(order.getOwnerUserId())
        ));

        assertTrue(orders.stream().anyMatch(
                order -> order.getId().equals(firstOrder.getId())
        ));
    }

    @Test
    void createOrder_ShouldNotCreateDuplicate_WhenIdempotencyKeyExists() {

        CreateOrderRequest request = createRequest("C905");

        FoodOrder firstOrder =
                orderService.createOrder(request, USER_ID);

        FoodOrder secondOrder =
                orderService.createOrder(request, USER_ID);

        assertEquals(firstOrder.getId(), secondOrder.getId());
        assertEquals(
                firstOrder.getIdempotencyKey(),
                secondOrder.getIdempotencyKey()
        );
    }

    @Test
    void getOrderById_ShouldThrowException_WhenOrderDoesNotExist() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getOrderById(99999L, USER_ID, false)
        );
    }

    @Test
    void getOrderById_ShouldRejectAccessToAnotherUsersOrder() {

        FoodOrder order =
                orderService.createOrder(createRequest("C906"), USER_ID);

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.getOrderById(
                        order.getId(), OTHER_USER_ID, false)
        );
    }

    @Test
    void updateOrderStatus_ShouldUpdateStatusInDatabase() {

        FoodOrder createdOrder =
                orderService.createOrder(createRequest("C907"), USER_ID);

        UpdateOrderStatusRequest request =
                new UpdateOrderStatusRequest(OrderStatus.PLACED);

        FoodOrder updatedOrder =
                orderService.updateOrderStatus(
                        createdOrder.getId(), request, USER_ID, false);

        assertEquals(OrderStatus.PLACED, updatedOrder.getStatus());

        FoodOrder savedOrder =
                orderService.getOrderById(
                        createdOrder.getId(), USER_ID, false);

        assertEquals(OrderStatus.PLACED, savedOrder.getStatus());
    }

    @Test
    void updateOrderStatus_ShouldRejectInvalidTransition() {

        FoodOrder createdOrder =
                orderService.createOrder(createRequest("C908"), USER_ID);

        UpdateOrderStatusRequest request =
                new UpdateOrderStatusRequest(OrderStatus.DELIVERED);

        assertThrows(
                IllegalStateException.class,
                () -> orderService.updateOrderStatus(
                        createdOrder.getId(), request, USER_ID, false)
        );
    }
}
