package com.cliniccare.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    @Test
    void allowsConfiguredFrontendOriginForApiRequests() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/auth/login");

        CorsConfiguration cors = new SecurityConfig()
                .corsConfigurationSource("https://mangalmurti-clinic-care.vercel.app/")
                .getCorsConfiguration(request);

        assertThat(cors.getAllowedOrigins())
                .contains("http://localhost:5173", "https://mangalmurti-clinic-care.vercel.app");
    }
}
