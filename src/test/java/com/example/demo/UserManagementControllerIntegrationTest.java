package com.example.demo;

import com.example.demo.dto.UserSummary;
import com.example.demo.servise.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = com.example.demo.controller.UserManagementController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = com.example.demo.security.JwtAuthenticationFilter.class))
@AutoConfigureMockMvc
@Import(ControllerMethodSecurityTestConfig.class)
class UserManagementControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserAdminService userAdminService;
        // Test to verify that listUsers() returns safe summaries and requires admin role
    @Test
    void listUsersShouldReturnSafeSummariesAndRequireAdminRole() throws Exception {
        when(userAdminService.getUsers())
                .thenReturn(List.of(new UserSummary(3L, "Sam", "sam@example.com", "USER")));

        mockMvc.perform(get("/api/users").with(authenticatedAs("admin", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Sam"))
                .andExpect(jsonPath("$[0].email").value("sam@example.com"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        mockMvc.perform(get("/api/users").with(authenticatedAs("member", "USER")))
                .andExpect(status().isForbidden());
    }

    // Test to verify that updateRole() binds the request and returns the updated summary
    @Test
    void updateRoleShouldBindRequestAndReturnUpdatedSummary() throws Exception {
        when(userAdminService.updateRole(3L, "ADMIN", "admin@example.com"))
                .thenReturn(new UserSummary(3L, "Sam", "sam@example.com", "ADMIN"));

        mockMvc.perform(put("/api/users/3/role")
                        .with(authenticatedAs("admin@example.com", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        verify(userAdminService).updateRole(3L, "ADMIN", "admin@example.com");
    }

        private RequestPostProcessor authenticatedAs(String username, String authority) {
                return request -> {
                        var context = SecurityContextHolder.createEmptyContext();
                        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                                        username, "", List.of(new SimpleGrantedAuthority(authority))));
                        MockHttpSession session = (MockHttpSession) request.getSession(true);
                        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
                        return request;
                };
        }
}
