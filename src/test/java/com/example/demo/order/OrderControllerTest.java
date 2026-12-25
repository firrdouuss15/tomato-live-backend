
package com.example.demo.order;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderService orderService;

    private FoodOrder createSampleOrder() {
        FoodOrder order = new FoodOrder();
        order.setCustomerId("C101");
        order.setRestaurantId("R201");
        order.setTotal(new BigDecimal("450.00"));
        order.setStatus(OrderStatus.PLACED);
        order.setIdempotencyKey("IDEM-TEST-001");
        order.setOwnerUserId(1L);
        return order;
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor userJwt() {
        return jwt()
                .jwt(token -> token.claim("userId", 1L))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor adminJwt() {
        return jwt()
                .jwt(token -> token.claim("userId", 2L))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void getAllOrders_ShouldReturnOrderList() throws Exception {

        when(orderService.getAllOrders(1L, false))
                .thenReturn(List.of(createSampleOrder()));

        mockMvc.perform(get("/api/orders").with(userJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value("C101"));

        verify(orderService).getAllOrders(1L, false);
    }

    @Test
    void getAllOrders_ShouldAllowAdminToViewAllOrders() throws Exception {

        when(orderService.getAllOrders(2L, true))
                .thenReturn(List.of(createSampleOrder()));

        mockMvc.perform(get("/api/orders").with(adminJwt()))
                .andExpect(status().isOk());

        verify(orderService).getAllOrders(2L, true);
    }

    @Test
    void getOrderById_ShouldReturnOrder() throws Exception {

        when(orderService.getOrderById(1L, 1L, false))
                .thenReturn(createSampleOrder());

        mockMvc.perform(get("/api/orders/1").with(userJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("C101"));

        verify(orderService).getOrderById(1L, 1L, false);
    }

    @Test
    void createOrder_ShouldReturnCreatedOrder() throws Exception {

        when(orderService.createOrder(any(CreateOrderRequest.class), eq(1L)))
                .thenReturn(createSampleOrder());

        mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType("application/json")
                        .content("""
                                {
                                  "customerId": "C101",
                                  "restaurantId": "R201",
                                  "total": 450.00,
                                  "idempotencyKey": "IDEM-TEST-001"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("C101"));

        verify(orderService).createOrder(
                any(CreateOrderRequest.class), eq(1L));
    }

    @Test
    void updateOrder_ShouldReturnUpdatedOrder() throws Exception {

        when(orderService.updateOrder(
                eq(1L), any(UpdateOrderRequest.class), eq(1L), eq(false)))
                .thenReturn(createSampleOrder());

        mockMvc.perform(put("/api/orders/1")
                        .with(userJwt())
                        .contentType("application/json")
                        .content("""
                                {
                                  "customerId": "C101",
                                  "restaurantId": "R201",
                                  "total": 450.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("C101"));

        verify(orderService).updateOrder(
                eq(1L), any(UpdateOrderRequest.class), eq(1L), eq(false));
    }

    @Test
    void deleteOrder_ShouldReturnSuccessMessage() throws Exception {

        doNothing().when(orderService).deleteOrder(1L, 1L, false);

        mockMvc.perform(delete("/api/orders/1").with(userJwt()))
                .andExpect(status().isOk())
                .andExpect(content().string("Order deleted successfully"));

        verify(orderService).deleteOrder(1L, 1L, false);
    }

    @Test
    void updateOrderStatus_ShouldReturnUpdatedStatus() throws Exception {

        FoodOrder order = createSampleOrder();
        order.setStatus(OrderStatus.ACCEPTED);

        when(orderService.updateOrderStatus(
                eq(1L), any(UpdateOrderStatusRequest.class), eq(1L), eq(false)))
                .thenReturn(order);

        mockMvc.perform(patch("/api/orders/1/status")
                        .with(userJwt())
                        .contentType("application/json")
                        .content("""
                                {
                                  "status": "ACCEPTED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        verify(orderService).updateOrderStatus(
                eq(1L), any(UpdateOrderStatusRequest.class), eq(1L), eq(false));
    }
}
