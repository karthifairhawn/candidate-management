package com.hiring.candidate.features.users.controller;

import com.hiring.candidate.features.users.dto.AuthResponse;
import com.hiring.candidate.features.users.dto.LoginRequest;
import com.hiring.candidate.features.users.dto.SetPasswordRequest;
import com.hiring.candidate.features.users.dto.SignupRequest;
import com.hiring.candidate.features.users.service.contracts.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signup(@Valid @RequestBody SignupRequest request) {
        return userService.signup(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request);
    }

    @PostMapping("/set-password")
    public AuthResponse setInitialPassword(@Valid @RequestBody SetPasswordRequest request) {
        return userService.setInitialPassword(request);
    }
}
