package com.tutorsync.auth.controller;

import com.tutorsync.auth.dto.UserSummaryResponse;
import com.tutorsync.auth.entity.AccountStatus;
import com.tutorsync.auth.security.GatewayHeaderAuthFilter;
import com.tutorsync.auth.security.SecurityConfig;
import com.tutorsync.auth.service.AuthService;
import com.tutorsync.common.security.SecurityConstants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminUserController.class)
@Import({SecurityConfig.class, GatewayHeaderAuthFilter.class})
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void listUsers_asStudent_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .header(SecurityConstants.HEADER_USER_ID, UUID.randomUUID().toString())
                        .header(SecurityConstants.HEADER_USER_ROLE, "STUDENT"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listUsers_asAdmin_returnsOk() throws Exception {
        var user = UserSummaryResponse.builder()
                .id(UUID.randomUUID())
                .email("admin@tutorsync.com")
                .fullName("Admin User")
                .status(AccountStatus.ACTIVE)
                .roles(Set.of("ADMIN"))
                .build();

        when(authService.listUsers(any(), any())).thenReturn(new PageImpl<>(List.of(user)));

        mockMvc.perform(get("/api/admin/users")
                        .header(SecurityConstants.HEADER_USER_ID, UUID.randomUUID().toString())
                        .header(SecurityConstants.HEADER_USER_ROLE, "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].email").value("admin@tutorsync.com"));
    }
}
