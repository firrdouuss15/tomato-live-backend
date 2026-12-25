
package com.example.demo.admin;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminService adminService;

    @Test
    void getAllUsers_ShouldReturn200() throws Exception {

        AdminUserResponse user = new AdminUserResponse(
                1L,
                "user@example.com",
                "ROLE_USER",
                true,
                LocalDateTime.now()
        );

        when(adminService.getAllUsers())
                .thenReturn(List.of(user));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email")
                        .value("user@example.com"))
                .andExpect(jsonPath("$[0].role")
                        .value("ROLE_USER"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void getAllUsers_ShouldReturnEmptyList() throws Exception {

        when(adminService.getAllUsers())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void updateUserStatus_ShouldEnableUser() throws Exception {

        AdminUserResponse user = new AdminUserResponse(
                1L,
                "user@example.com",
                "ROLE_USER",
                true,
                LocalDateTime.now()
        );

        when(adminService.updateUserStatus(1L, true))
                .thenReturn(user);

        mockMvc.perform(
                        patch("/api/admin/users/1/status")
                                .param("enabled", "true")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void updateUserStatus_ShouldDisableUser() throws Exception {

        AdminUserResponse user = new AdminUserResponse(
                1L,
                "user@example.com",
                "ROLE_USER",
                false,
                LocalDateTime.now()
        );

        when(adminService.updateUserStatus(1L, false))
                .thenReturn(user);

        mockMvc.perform(
                        patch("/api/admin/users/1/status")
                                .param("enabled", "false")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void updateUserRole_ShouldPromoteUserToAdmin() throws Exception {

        AdminUserResponse user = new AdminUserResponse(
                1L,
                "user@example.com",
                "ROLE_ADMIN",
                true,
                LocalDateTime.now()
        );

        when(adminService.updateUserRole(1L, "ROLE_ADMIN"))
                .thenReturn(user);

        mockMvc.perform(
                        patch("/api/admin/users/1/role")
                                .param("role", "ROLE_ADMIN")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));
    }

    @Test
    void updateUserRole_ShouldDemoteAdminToUser() throws Exception {

        AdminUserResponse user = new AdminUserResponse(
                1L,
                "admin@example.com",
                "ROLE_USER",
                true,
                LocalDateTime.now()
        );

        when(adminService.updateUserRole(1L, "ROLE_USER"))
                .thenReturn(user);

        mockMvc.perform(
                        patch("/api/admin/users/1/role")
                                .param("role", "ROLE_USER")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.role").value("ROLE_USER"));
    }
}
