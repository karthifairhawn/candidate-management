package com.hiring.candidate.features.users.controller;

import com.hiring.candidate.TestSecuritySupport;
import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.common.GlobalExceptionHandler;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(TestSecuritySupport.principalResolver(TestSecuritySupport.adminPrincipal()))
                .build();
    }

    @Test
    void getMe_returns200() throws Exception {
        UserResponse user = new UserResponse(1L, "Alex", "Morgan", "admin@acme.io", Role.ADMIN, 10L, true, Instant.now(), Instant.now());
        when(userService.getById(1L)).thenReturn(user);

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@acme.io"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void updateMe_returns200_whenValid() throws Exception {
        UserResponse updated = new UserResponse(1L, "Alexa", "Morgan", "admin@acme.io", Role.ADMIN, 10L, true, Instant.now(), Instant.now());
        when(userService.updateProfile(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Alexa\",\"lastName\":\"Morgan\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Alexa"));
    }

    @Test
    void updateMe_returns400_whenFirstNameBlank() throws Exception {
        mockMvc.perform(put("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Morgan\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void changePassword_returns204_whenValid() throws Exception {
        doNothing().when(userService).changePassword(eq(1L), any());

        mockMvc.perform(put("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"OldPass123!\",\"newPassword\":\"NewPass123!\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void changePassword_returns400_whenOldPasswordIncorrect() throws Exception {
        doThrow(new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect"))
                .when(userService).changePassword(eq(1L), any());

        mockMvc.perform(put("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"WrongPass!\",\"newPassword\":\"NewPass123!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect"));
    }

    @Test
    void changePassword_returns400_whenNewPasswordTooShort() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldPassword\":\"OldPass123!\",\"newPassword\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newPassword").exists());
    }

    @Test
    void listOrganisationUsers_returns200() throws Exception {
        UserResponse u1 = new UserResponse(1L, "Alex", "Morgan", "admin@acme.io", Role.ADMIN, 10L, true, Instant.now(), Instant.now());
        UserResponse u2 = new UserResponse(2L, "Elena", "Rossi", "elena@acme.io", Role.MEMBER, 10L, true, Instant.now(), Instant.now());
        when(userService.listByOrganisation(10L)).thenReturn(List.of(u1, u2));

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].email").value("elena@acme.io"));
    }

    @Test
    void createUser_returns201_whenValid() throws Exception {
        UserResponse invited = new UserResponse(3L, "David", "Okafor", "david@acme.io", Role.MEMBER, 10L, false, Instant.now(), Instant.now());
        when(userService.createUser(eq(10L), any())).thenReturn(invited);

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"David\",\"lastName\":\"Okafor\",\"email\":\"david@acme.io\",\"role\":\"MEMBER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("david@acme.io"));
    }

    @Test
    void createUser_returns409_whenEmailAlreadyExists() throws Exception {
        when(userService.createUser(eq(10L), any()))
                .thenThrow(new ApiException(HttpStatus.CONFLICT, "An account with this email already exists"));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"David\",\"lastName\":\"Okafor\",\"email\":\"david@acme.io\",\"role\":\"MEMBER\"}"))
                .andExpect(status().isConflict());
    }
}
