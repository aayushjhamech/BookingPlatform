package com.xyz.booking.controller;

import com.xyz.booking.security.JwtAuthenticationFilter;
import com.xyz.booking.security.JwtService;
import com.xyz.booking.security.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = PartnerController.class,
        excludeAutoConfiguration = SecurityAutoConfiguration.class
)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class
})
@TestPropertySource(properties = {
        "app.security.jwt.secret=ThisIsATestSecretKeyForJwtMustBe32CharsOrMore12345",
        "app.security.jwt.expiration-ms=3600000"
})
class PartnerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private String customerToken;
    private String partnerToken;

    @BeforeEach
    void setUp() {
        customerToken = jwtService.generateToken(101L, "customer1", "ROLE_CUSTOMER");
        partnerToken = jwtService.generateToken(201L, "partner1", "ROLE_PARTNER");
    }

    @Test
    void dashboard_shouldRejectCustomer() throws Exception {
        mockMvc.perform(get("/api/partner/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboard_shouldAllowPartner() throws Exception {
        mockMvc.perform(get("/api/partner/dashboard")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Partner dashboard access granted"));
    }
}