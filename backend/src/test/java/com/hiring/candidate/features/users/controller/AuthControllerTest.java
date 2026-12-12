package com.hiring.candidate.features.users.controller;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.common.GlobalExceptionHandler;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.users.dto.AuthResponse;
import com.hiring.candidate.features.users.dto.UserResponse;
import com.hiring.candidate.features.users.entity.Role;
import com.hiring.candidate.features.users.service.contracts.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AuthResponse sampleAuthResponse() {
        UserResponse user = new UserResponse(1L, "Alex", "Morgan", "alex@acme.io", Role.ADMIN, 10L, true, Instant.now(), Instant.now());
        OrganisationResponse org = new OrganisationResponse(10L, "Acme", "acme.io", "Tech", "Desc", Instant.now(), Instant.now());
        return new AuthResponse("jwt-token-123", user, org);
    }

    @Test
    void signup_returns201_whenValid() throws Exception {
        when(userService.signup(any())).thenReturn(sampleAuthResponse());

        String body = """
                {
                  "firstName": "Alex",
                  "lastName": "Morgan",
                  "email": "alex@acme.io",
                  "password": "Password123!",
                  "organisation": {
                    "name": "Acme",
                    "domain": "acme.io",
                    "industry": "Tech"
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token-123"))
                .andExpect(jsonPath("$.user.email").value("alex@acme.io"))
                .andExpect(jsonPath("$.organisation.name").value("Acme"));
    }

    @Test
    void signup_returns400_whenValidationFails() throws Exception {
        String body = """
                {
                  "firstName": "",
                  "lastName": "Morgan",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void signup_returns409_whenEmailAlreadyExists() throws Exception {
        when(userService.signup(any()))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "An account with this email already exists"));

        String body = """
                {
                  "firstName": "Alex",
                  "lastName": "Morgan",
                  "email": "alex@acme.io",
                  "password": "Password123!",
                  "organisation": { "name": "Acme" }
                }
                """;

        mockMvc.perform(post("/api/v1/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists"));
    }

    @Test
    void login_returns200_whenValidCredentials() throws Exception {
        when(userService.login(any())).thenReturn(sampleAuthResponse());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@acme.io\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-123"));
    }

    @Test
    void login_returns401_whenInvalidCredentials() throws Exception {
        when(userService.login(any()))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@acme.io\",\"password\":\"wrongpass\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void login_returns428_whenInvitedUserNeedsPasswordSetup() throws Exception {
        when(userService.login(any()))
                .thenThrow(new ApiException(HttpStatus.PRECONDITION_REQUIRED, "PASSWORD_SETUP_REQUIRED"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invited@acme.io\",\"password\":\"anything\"}"))
                .andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.message").value("PASSWORD_SETUP_REQUIRED"));
    }

    @Test
    void setInitialPassword_returns200_whenValid() throws Exception {
        when(userService.setInitialPassword(any())).thenReturn(sampleAuthResponse());

        mockMvc.perform(post("/api/v1/auth/set-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invited@acme.io\",\"password\":\"NewPass123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-123"));
    }

    @Test
    void setInitialPassword_returns409_whenPasswordAlreadySet() throws Exception {
        when(userService.setInitialPassword(any()))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "Password is already set for this account."));

        mockMvc.perform(post("/api/v1/auth/set-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@acme.io\",\"password\":\"NewPass123!\"}"))
                .andExpect(status().isConflict());
    }
}
