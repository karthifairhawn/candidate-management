package com.hiring.candidate.features.users.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.security.JwtService;
import com.hiring.candidate.components.security.UserPrincipal;
import com.hiring.candidate.features.organisation.dto.OrganisationResponse;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import com.hiring.candidate.features.users.dao.UserDao;
import com.hiring.candidate.features.users.dto.AuthResponse;
import com.hiring.candidate.features.users.dto.ChangePasswordRequest;
import com.hiring.candidate.features.users.dto.CreateUserRequest;
import com.hiring.candidate.features.users.dto.LoginRequest;
import com.hiring.candidate.features.users.dto.SetPasswordRequest;
import com.hiring.candidate.features.users.dto.SignupRequest;
import com.hiring.candidate.features.users.dto.UpdateProfileRequest;
import com.hiring.candidate.features.users.dto.UserResponse;
import com.hiring.candidate.features.users.entity.Role;
import com.hiring.candidate.features.users.entity.User;
import com.hiring.candidate.features.users.service.contracts.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserDao userDao;
    private final OrganisationService organisationService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserServiceImpl(
            UserDao userDao,
            OrganisationService organisationService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userDao = userDao;
        this.organisationService = organisationService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userDao.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Organisation organisation = organisationService.createOrganisation(request.organisation());

        User adminUser = new User();
        adminUser.setFirstName(request.firstName().trim());
        adminUser.setLastName(request.lastName().trim());
        adminUser.setEmail(normalizedEmail);
        adminUser.setPasswordHash(passwordEncoder.encode(request.password()));
        adminUser.setRole(Role.ADMIN);
        adminUser.setOrganisation(organisation);

        User savedUser = userDao.save(adminUser);
        return buildAuthResponse(savedUser, organisation);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userDao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new ApiException(
                    HttpStatus.PRECONDITION_REQUIRED,
                    "PASSWORD_SETUP_REQUIRED"
            );
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        Organisation organisation = user.getOrganisation();
        return buildAuthResponse(user, organisation);
    }

    @Override
    @Transactional
    public AuthResponse setInitialPassword(SetPasswordRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userDao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No invited account found for this email"));

        if (user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            throw new ApiException(HttpStatus.CONFLICT, "Password is already set for this account. Please sign in.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.password()));
        User savedUser = userDao.save(user);
        return buildAuthResponse(savedUser, savedUser.getOrganisation());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        return UserResponse.from(userDao.save(user));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userDao.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> listByOrganisation(Long organisationId) {
        return userDao.findByOrganisationId(organisationId).stream()
                .map(UserResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse createUser(Long organisationId, CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userDao.existsByEmail(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Organisation organisation = organisationService.getEntityById(organisationId);

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash("");
        user.setRole(request.role() != null ? request.role() : Role.MEMBER);
        user.setOrganisation(organisation);

        return UserResponse.from(userDao.save(user));
    }

    private AuthResponse buildAuthResponse(User user, Organisation organisation) {
        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                user.getEmail(),
                organisation.getId(),
                user.getRole().name()
        );
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, UserResponse.from(user), OrganisationResponse.from(organisation));
    }
}
