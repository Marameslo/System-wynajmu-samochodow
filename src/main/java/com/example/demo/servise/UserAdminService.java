package com.example.demo.servise;

import com.example.demo.Models.UserModel;
import com.example.demo.dto.UserSummary;
import com.example.demo.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;

@Service
public class UserAdminService {

    private static final List<String> ALLOWED_ROLES = List.of("USER", "ADMIN");

    private final UserRepository userRepository;

    public UserAdminService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    // Get a list of all users
    @Transactional(readOnly = true)
    public List<UserSummary> getUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(this::toSummary)
                .toList();
    }

    // Update a user's role
    @Transactional
    public UserSummary updateRole(Long userId, String requestedRole, String currentAdminEmail) {
        String role = requestedRole == null ? "" : requestedRole.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role)) {
            throw new IllegalArgumentException("Role must be USER or ADMIN.");
        }

        UserModel user = userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found."));
        if (user.getEmail().equalsIgnoreCase(currentAdminEmail)) {
            throw new IllegalStateException("You cannot change your own role.");
        }

        user.setRole(role);
        return toSummary(userRepository.save(user));
    }

    // Convert a UserModel to a UserSummary
    private UserSummary toSummary(UserModel user) {
        String role = user.getRole();
        if (role != null && role.startsWith("ROLE_")) {
            role = role.substring("ROLE_".length());
        }
        return new UserSummary(user.getId(), user.getName(), user.getEmail(),
                role == null || role.isBlank() ? "USER" : role);
    }
}
