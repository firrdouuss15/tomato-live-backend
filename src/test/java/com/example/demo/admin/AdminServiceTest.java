
package com.example.demo.admin;

import com.example.demo.auth.AppUser;
import com.example.demo.auth.AppUserRepository;
import com.example.demo.order.ResourceNotFoundException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private AdminService adminService;

    @Test
    void getAllUsers_ShouldReturnUserDetails() {

        AppUser user = mock(AppUser.class);

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getRole()).thenReturn("ROLE_USER");
        when(user.isEnabled()).thenReturn(true);

        LocalDateTime createdAt = LocalDateTime.now();
        when(user.getCreatedAt()).thenReturn(createdAt);

        when(appUserRepository.findAll()).thenReturn(List.of(user));

        List<AdminUserResponse> result = adminService.getAllUsers();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("user@example.com", result.get(0).email());
        assertEquals("ROLE_USER", result.get(0).role());
        assertTrue(result.get(0).enabled());
        assertEquals(createdAt, result.get(0).createdAt());

        verify(appUserRepository, times(1)).findAll();
    }

    @Test
    void getAllUsers_ShouldReturnEmptyList_WhenNoUsersExist() {

        when(appUserRepository.findAll()).thenReturn(List.of());

        List<AdminUserResponse> result = adminService.getAllUsers();

        assertTrue(result.isEmpty());

        verify(appUserRepository, times(1)).findAll();
    }

    @Test
    void updateUserStatus_ShouldEnableUser() {

        AppUser user = mock(AppUser.class);

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getRole()).thenReturn("ROLE_USER");
        when(user.isEnabled()).thenReturn(true);

        when(appUserRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(appUserRepository.save(user)).thenReturn(user);

        AdminUserResponse result =
                adminService.updateUserStatus(1L, true);

        verify(user).setEnabled(true);
        verify(appUserRepository).save(user);

        assertEquals(1L, result.id());
        assertTrue(result.enabled());
    }

    @Test
    void updateUserStatus_ShouldDisableUser() {

        AppUser user = mock(AppUser.class);

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getRole()).thenReturn("ROLE_USER");
        when(user.isEnabled()).thenReturn(false);

        when(appUserRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(appUserRepository.save(user)).thenReturn(user);

        AdminUserResponse result =
                adminService.updateUserStatus(1L, false);

        verify(user).setEnabled(false);
        verify(appUserRepository).save(user);

        assertEquals(1L, result.id());
        assertFalse(result.enabled());
    }

    @Test
    void updateUserStatus_ShouldThrowException_WhenUserNotFound() {

        when(appUserRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> adminService.updateUserStatus(999L, false)
        );

        verify(appUserRepository, never()).save(any());
    }

    @Test
    void updateUserRole_ShouldPromoteUserToAdmin() {

        AppUser user = mock(AppUser.class);

        AtomicReference<String> role =
                new AtomicReference<>("ROLE_USER");

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getRole()).thenAnswer(invocation -> role.get());
        when(user.isEnabled()).thenReturn(true);

        doAnswer(invocation -> {
            role.set(invocation.getArgument(0));
            return null;
        }).when(user).setRole("ROLE_ADMIN");

        when(appUserRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(appUserRepository.save(user)).thenReturn(user);

        AdminUserResponse result =
                adminService.updateUserRole(1L, "ROLE_ADMIN");

        assertEquals("ROLE_ADMIN", result.role());

        verify(user).setRole("ROLE_ADMIN");
        verify(appUserRepository).save(user);
    }

    @Test
    void updateUserRole_ShouldDemoteAdminToUser_WhenOtherAdminsExist() {

        AppUser user = mock(AppUser.class);

        AtomicReference<String> role =
                new AtomicReference<>("ROLE_ADMIN");

        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("admin@example.com");
        when(user.getRole()).thenAnswer(invocation -> role.get());
        when(user.isEnabled()).thenReturn(true);

        doAnswer(invocation -> {
            role.set(invocation.getArgument(0));
            return null;
        }).when(user).setRole("ROLE_USER");

        when(appUserRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(appUserRepository.countByRole("ROLE_ADMIN"))
                .thenReturn(2L);

        when(appUserRepository.save(user)).thenReturn(user);

        AdminUserResponse result =
                adminService.updateUserRole(1L, "ROLE_USER");

        assertEquals("ROLE_USER", result.role());

        verify(user).setRole("ROLE_USER");
        verify(appUserRepository).save(user);
    }

    @Test
    void updateUserRole_ShouldPreventDemotionOfLastAdmin() {

        AppUser user = mock(AppUser.class);

        when(user.getRole()).thenReturn("ROLE_ADMIN");

        when(appUserRepository.findById(1L))
                .thenReturn(Optional.of(user));

        when(appUserRepository.countByRole("ROLE_ADMIN"))
                .thenReturn(1L);

        assertThrows(
                IllegalStateException.class,
                () -> adminService.updateUserRole(1L, "ROLE_USER")
        );

        verify(user, never()).setRole(anyString());
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void updateUserRole_ShouldRejectInvalidRole() {

        assertThrows(
                IllegalStateException.class,
                () -> adminService.updateUserRole(1L, "ROLE_SUPERADMIN")
        );

        verify(appUserRepository, never()).findById(any());
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void updateUserRole_ShouldThrowException_WhenUserNotFound() {

        when(appUserRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> adminService.updateUserRole(999L, "ROLE_ADMIN")
        );

        verify(appUserRepository, never()).save(any());
    }
}
