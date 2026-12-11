package com.hiring.candidate.features.users.service.contracts;

import com.hiring.candidate.features.users.dto.AuthResponse;
import com.hiring.candidate.features.users.dto.ChangePasswordRequest;
import com.hiring.candidate.features.users.dto.CreateUserRequest;
import com.hiring.candidate.features.users.dto.LoginRequest;
import com.hiring.candidate.features.users.dto.SetPasswordRequest;
import com.hiring.candidate.features.users.dto.SignupRequest;
import com.hiring.candidate.features.users.dto.UpdateProfileRequest;
import com.hiring.candidate.features.users.dto.UserResponse;

import java.util.List;

public interface UserService {

    AuthResponse signup(SignupRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse setInitialPassword(SetPasswordRequest request);

    UserResponse getById(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    List<UserResponse> listByOrganisation(Long organisationId);

    UserResponse createUser(Long organisationId, CreateUserRequest request);
}
