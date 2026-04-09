package com.xyz.booking.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xyz.booking.controller.AdminController;
import com.xyz.booking.controller.AuthController;
import com.xyz.booking.controller.PartnerController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        AdminController.class,
        PartnerController.class
})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class
})
@TestPropertySource(properties = {
        "app.security.jwt.secret=ThisIsATestSecretKeyForJwtMustBe32CharsOrMore12345",
        "app.security.jwt.expiration-ms=3600000"
})
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String customerToken;
    private String partnerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        customerToken = jwtService.generateToken(101L, "customer1", "ROLE_CUSTOMER");
        partnerToken = jwtService.generateToken(201L, "partner1", "ROLE_PARTNER");
        adminToken = jwtService.generateToken(301L, "admin1", "ROLE_ADMIN");
    }

    @Test
    void partnerEndpoint_shouldReturnUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/partner/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void partnerEndpoint_shouldReturnForbiddenForCustomerToken() throws Exception {
        mockMvc.perform(get("/api/partner/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void partnerEndpoint_shouldAllowPartner() throws Exception {
        mockMvc.perform(get("/api/partner/dashboard")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Partner dashboard access granted")));
    }

    @Test
    void adminEndpoint_shouldAllowAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/health-summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    @Test
    void adminEndpoint_shouldReturnForbiddenForPartner() throws Exception {
        mockMvc.perform(get("/api/admin/health-summary")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isForbidden());
    }
}