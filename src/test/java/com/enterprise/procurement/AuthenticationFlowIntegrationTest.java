package com.enterprise.procurement;

import com.enterprise.procurement.auth.AppUser;
import com.enterprise.procurement.auth.AppUserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthenticationFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registrationHashesPasswordAndAllowsSignInByUsername() throws Exception {
        String password = "Procflow-Secure-2026!";

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("email", "new.user@example.com")
                        .param("username", "new.user")
                        .param("password", password)
                        .param("confirmPassword", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        AppUser user = appUserRepository.findByEmailIgnoreCaseOrUsernameIgnoreCase(
                "new.user@example.com", "new.user").orElseThrow();
        assertThat(user.getPasswordHash()).isNotEqualTo(password);
        assertThat(passwordEncoder.matches(password, user.getPasswordHash())).isTrue();

        MvcResult signIn = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("identity", "new.user")
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) signIn.getRequest().getSession(false);
        assertThat(session).isNotNull();
        mockMvc.perform(get("/dashboard").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/purchase-orders/metrics").session(session))
                .andExpect(status().isOk());

        MvcResult csrfResult = mockMvc.perform(get("/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode csrf = objectMapper.readTree(csrfResult.getResponse().getContentAsString());
        assertThat(csrf.path("token").asText()).isNotBlank();

        mockMvc.perform(post("/logout")
                        .session(session)
                        .header(csrf.path("headerName").asText(), csrf.path("token").asText()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void dashboardRedirectsUnauthenticatedVisitorsToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/api/v1/suppliers"))
                .andExpect(status().is3xxRedirection());

    }

    @Test
    void loginAndRegistrationPagesArePublic() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Email ID / Username")));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirm Password")));
    }

    @Test
    void registrationRejectsMismatchedPasswordsAndInvalidEmail() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("email", "not-an-email")
                        .param("username", "new.user")
                        .param("password", "Procflow-Secure-2026!")
                        .param("confirmPassword", "another-password"))
                .andExpect(status().isOk());

        assertThat(appUserRepository.existsByUsernameIgnoreCase("new.user")).isFalse();
    }
}
