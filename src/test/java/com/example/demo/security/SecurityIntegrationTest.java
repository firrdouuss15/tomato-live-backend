
package com.example.demo.security;

import com.example.demo.auth.AuthService;
import com.example.demo.auth.AppUser;
import com.example.demo.auth.AppUserRepository;
import com.example.demo.auth.RegisterRequest;
import com.example.demo.auth.LoginRequest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.rabbitmq.listener.simple.auto-startup=false",
                "spring.rabbitmq.listener.direct.auto-startup=false"
        }
)
class SecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private AuthService authService;

    @Autowired
    private AppUserRepository appUserRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    private String baseUrl;
    private String accessToken;
    private String adminAccessToken;

    @BeforeEach
    void setUp() {

        baseUrl = "http://localhost:" + port;

        String email = "security-test@example.com";
        String adminEmail = "security-admin-test@example.com";

        appUserRepository.findByEmail(email)
                .ifPresent(appUserRepository::delete);

        appUserRepository.findByEmail(adminEmail)
                .ifPresent(appUserRepository::delete);

        // Create normal user
        authService.register(
                new RegisterRequest(email, "Test@12345")
        );

        accessToken = authService.login(
                new LoginRequest(email, "Test@12345")
        ).accessToken();

        // Create admin test user
        authService.register(
                new RegisterRequest(adminEmail, "Admin@12345")
        );

        AppUser admin = appUserRepository.findByEmail(adminEmail)
                .orElseThrow();

        admin.setRole("ROLE_ADMIN");
        appUserRepository.saveAndFlush(admin);

        adminAccessToken = authService.login(
                new LoginRequest(adminEmail, "Admin@12345")
        ).accessToken();
    }

    private HttpResponse<String> sendGetRequest(
            String endpoint,
            String token
    ) throws Exception {

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + endpoint))
                .GET();

        if (token != null) {
            requestBuilder.header(
                    "Authorization",
                    "Bearer " + token
            );
        }

        return httpClient.send(
                requestBuilder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    @Test
    void requestWithoutToken_ShouldReturn401() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("/api/orders", null);

        assertEquals(401, response.statusCode());
    }

    @Test
    void requestWithValidToken_ShouldReturn200() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("/api/orders", accessToken);

        assertEquals(200, response.statusCode());
    }

    @Test
    void requestWithInvalidToken_ShouldReturn401() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("/api/orders", "invalid.jwt.token");

        assertEquals(401, response.statusCode());
    }

    @Test
    void userRole_ShouldNotAccessAdminEndpoint() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("/api/admin/users", accessToken);

        assertEquals(403, response.statusCode());
    }

    @Test
    void adminRole_ShouldAccessAdminEndpoint() throws Exception {

        HttpResponse<String> response =
                sendGetRequest("/api/admin/users", adminAccessToken);

        assertEquals(200, response.statusCode());
    }
}
