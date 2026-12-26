
package com.example.demo.order;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

@SpringBootTest(
        properties = {
                "spring.rabbitmq.listener.simple.auto-startup=false",
                "spring.rabbitmq.listener.direct.auto-startup=false"
        }
)
@AutoConfigureMockMvc
class OrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private RequestPostProcessor userJwt() {
        return jwt()
                .jwt(token -> token.claim("userId", 9001L))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private String uniqueKey(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private Long extractOrderId(String response) {

        int idPosition = response.indexOf("\"id\"");

        if (idPosition == -1) {
            throw new IllegalStateException(
                    "Order ID not found in response: " + response);
        }

        int colonPosition = response.indexOf(":", idPosition);

        if (colonPosition == -1) {
            throw new IllegalStateException(
                    "Order ID separator not found: " + response);
        }

        int start = colonPosition + 1;

        while (start < response.length()
                && Character.isWhitespace(response.charAt(start))) {
            start++;
        }

        int end = start;

        while (end < response.length()
                && Character.isDigit(response.charAt(end))) {
            end++;
        }

        if (start == end) {
            throw new IllegalStateException(
                    "Valid Order ID not found: " + response);
        }

        return Long.parseLong(response.substring(start, end));
    }

    @Test
    void getAllOrders_ShouldReturn200() throws Exception {

        mockMvc.perform(get("/api/orders")
                        .with(userJwt()))
                .andExpect(status().isOk());
    }

    @Test
    void createOrder_ShouldReturn200() throws Exception {

        String requestJson = """
                {
                    "customerId": "C1001",
                    "restaurantId": "R1001",
                    "total": 750.00,
                    "idempotencyKey": "%s"
                }
                """.formatted(uniqueKey("API-TEST"));

        mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk());
    }

    @Test
    void getOrderById_ShouldReturn200() throws Exception {

        String requestJson = """
                {
                    "customerId": "C1002",
                    "restaurantId": "R1002",
                    "total": 850.00,
                    "idempotencyKey": "%s"
                }
                """.formatted(uniqueKey("API-GET-TEST"));

        String response = mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long orderId = extractOrderId(response);

        mockMvc.perform(get("/api/orders/" + orderId)
                        .with(userJwt()))
                .andExpect(status().isOk());
    }

    @Test
    void updateOrder_ShouldReturn200() throws Exception {

        String createJson = """
                {
                    "customerId": "C1003",
                    "restaurantId": "R1003",
                    "total": 900.00,
                    "idempotencyKey": "%s"
                }
                """.formatted(uniqueKey("API-PUT-TEST"));

        String response = mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long orderId = extractOrderId(response);

        String updateJson = """
                {
                    "customerId": "C1003",
                    "restaurantId": "R1003",
                    "total": 1200.00
                }
                """;

        mockMvc.perform(put("/api/orders/" + orderId)
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk());
    }

    @Test
    void deleteOrder_ShouldReturn200() throws Exception {

        String createJson = """
                {
                    "customerId": "C1004",
                    "restaurantId": "R1004",
                    "total": 1000.00,
                    "idempotencyKey": "%s"
                }
                """.formatted(uniqueKey("API-DELETE-TEST"));

        String response = mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long orderId = extractOrderId(response);

        mockMvc.perform(delete("/api/orders/" + orderId)
                        .with(userJwt()))
                .andExpect(status().isOk());
    }

    @Test
    void updateOrderStatus_ShouldReturn200() throws Exception {

        String createJson = """
                {
                    "customerId": "C1005",
                    "restaurantId": "R1005",
                    "total": 1100.00,
                    "idempotencyKey": "%s"
                }
                """.formatted(uniqueKey("API-PATCH"));

        String response = mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long orderId = extractOrderId(response);

        String statusJson = """
                {
                    "status": "PLACED"
                }
                """;

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusJson))
                .andExpect(status().isOk());
    }

    @Test
    void createOrder_ShouldReturn400_WhenRequestIsInvalid() throws Exception {

        String invalidJson = """
                {
                    "customerId": "",
                    "restaurantId": "R1006",
                    "total": -100.00,
                    "idempotencyKey": ""
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .with(userJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest());
    }
}
