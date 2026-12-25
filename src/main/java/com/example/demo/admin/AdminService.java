
package com.example.demo.admin;

import com.example.demo.auth.AppUser;
import com.example.demo.auth.AppUserRepository;
import com.example.demo.order.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final AppUserRepository appUserRepository;

    public AdminService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    public List<AdminUserResponse> getAllUsers() {

        return appUserRepository.findAll()
                .stream()
                .map(user -> new AdminUserResponse(
                        user.getId(),
                        user.getEmail(),
                        user.getRole(),
                        user.isEnabled(),
                        user.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public AdminUserResponse updateUserStatus(
            Long userId,
            boolean enabled
    ) {

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + userId
                        )
                );

        user.setEnabled(enabled);

        AppUser savedUser = appUserRepository.save(user);

        return convertToResponse(savedUser);
    }

    @Transactional
    public AdminUserResponse updateUserRole(
            Long userId,
            String role
    ) {

        if (!"ROLE_USER".equals(role)
                && !"ROLE_ADMIN".equals(role)) {
            throw new IllegalStateException(
                    "Invalid role. Allowed roles: ROLE_USER, ROLE_ADMIN"
            );
        }

        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: " + userId
                        )
                );

        if ("ROLE_ADMIN".equals(user.getRole())
                && "ROLE_USER".equals(role)) {

            long adminCount =
                    appUserRepository.countByRole("ROLE_ADMIN");

            if (adminCount <= 1) {
                throw new IllegalStateException(
                        "Cannot demote the last admin account"
                );
            }
        }

        user.setRole(role);

        AppUser savedUser = appUserRepository.save(user);

        return convertToResponse(savedUser);
    }

    private AdminUserResponse convertToResponse(AppUser user) {

        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}