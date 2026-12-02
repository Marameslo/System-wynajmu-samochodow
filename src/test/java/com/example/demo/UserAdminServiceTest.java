package com.example.demo;

import com.example.demo.Models.UserModel;
import com.example.demo.dto.UserSummary;
import com.example.demo.repository.UserRepository;
import com.example.demo.servise.UserAdminService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserAdminService userAdminService;

    // Test to verify that updateRole() changes the user's role and returns a safe UserSummary
    @Test
    void updateRoleChangesRoleAndReturnsSafeUserSummary() {
        UserModel user = new UserModel();
        user.setId(7L);
        user.setName("Sam");
        user.setEmail("sam@example.com");
        user.setPassword("secret");
        user.setRole("USER");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserSummary result = userAdminService.updateRole(7L, "admin", "admin@example.com");

        assertThat(result).isEqualTo(new UserSummary(7L, "Sam", "sam@example.com", "ADMIN"));
        assertThat(result.toString()).doesNotContain("secret");
        verify(userRepository).save(user);
    }

    // Test to verify that updateRole() rejects self-role changes and invalid roles
    @Test
    void updateRoleRejectsSelfChangeAndInvalidRoles() {
        UserModel admin = new UserModel();
        admin.setId(1L);
        admin.setEmail("admin@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> userAdminService.updateRole(1L, "USER", "admin@example.com"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> userAdminService.updateRole(1L, "SUPERUSER", "other@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
