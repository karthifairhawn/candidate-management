package com.hiring.candidate.features.users.service.implementations;

import com.hiring.candidate.components.common.ApiException;
import com.hiring.candidate.components.security.JwtService;
import com.hiring.candidate.features.organisation.dto.OrganisationRequest;
import com.hiring.candidate.features.organisation.entity.Organisation;
import com.hiring.candidate.features.organisation.service.contracts.OrganisationService;
import com.hiring.candidate.features.users.dao.UserDao;
import com.hiring.candidate.features.users.dto.AuthResponse;
import com.hiring.candidate.features.users.dto.ChangePasswordRequest;
import com.hiring.candidate.features.users.dto.CreateUserRequest;
import com.hiring.candidate.features.users.dto.LoginRequest;
import com.hiring.candidate.features.users.dto.SetPasswordRequest;
import com.hiring.candidate.features.users.dto.SignupRequest;
import com.hiring.candidate.features.users.dto.UserResponse;
import com.hiring.candidate.features.users.entity.Role;
import com.hiring.candidate.features.users.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserDao userDao;

    @Mock
    private OrganisationService organisationService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private UserServiceImpl userService;

    private Organisation sampleOrg() {
        Organisation org = new Organisation();
        ReflectionTestUtils.setField(org, "id", 10L);
        org.setName("Acme");
        return org;
    }

    private User sampleUser(Long id, String email, String hash, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setFirstName("Alex");
        u.setLastName("Morgan");
        u.setEmail(email);
        u.setPasswordHash(hash);
        u.setRole(role);
        u.setOrganisation(sampleOrg());
        return u;
    }

    @Test
    void signup_createsAdminAndOrganisation_andReturnsToken() {
        Organisation org = sampleOrg();
        when(userDao.existsByEmail("alex@acme.io")).thenReturn(false);
        when(organisationService.createOrganisation(any())).thenReturn(org);
        when(passwordEncoder.encode("Password123!")).thenReturn("encoded-hash");
        when(userDao.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });
        when(jwtService.generateToken(any())).thenReturn("jwt-123");

        SignupRequest req = new SignupRequest(
                new OrganisationRequest("Acme", "acme.io", "Tech", null),
                "Alex", "Morgan", "  Alex@Acme.io ", "Password123!"
        );
        AuthResponse res = userService.signup(req);

        assertThat(res.token()).isEqualTo("jwt-123");
        assertThat(res.user().email()).isEqualTo("alex@acme.io");
        assertThat(res.user().role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void signup_throws409_whenEmailAlreadyExists() {
        when(userDao.existsByEmail("alex@acme.io")).thenReturn(true);

        SignupRequest req = new SignupRequest(
                new OrganisationRequest("Acme", null, null, null),
                "Alex", "Morgan", "alex@acme.io", "Password123!"
        );

        assertThatThrownBy(() -> userService.signup(req))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void login_throws428_whenInvitedUserHasBlankPassword() {
        User invited = sampleUser(2L, "invited@acme.io", "", Role.MEMBER);
        when(userDao.findByEmail("invited@acme.io")).thenReturn(Optional.of(invited));

        assertThatThrownBy(() -> userService.login(new LoginRequest("invited@acme.io", "anything")))
                .isInstanceOf(ApiException.class)
                .hasMessage("PASSWORD_SETUP_REQUIRED")
                .extracting("status")
                .isEqualTo(HttpStatus.PRECONDITION_REQUIRED);
    }

    @Test
    void login_throws401_whenPasswordDoesNotMatch() {
        User user = sampleUser(1L, "alex@acme.io", "encoded-hash", Role.ADMIN);
        when(userDao.findByEmail("alex@acme.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(new LoginRequest("alex@acme.io", "wrong")))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void setInitialPassword_throws409_whenPasswordAlreadySet() {
        User user = sampleUser(1L, "alex@acme.io", "encoded-hash", Role.ADMIN);
        when(userDao.findByEmail("alex@acme.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.setInitialPassword(new SetPasswordRequest("alex@acme.io", "NewPass123!")))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void changePassword_updatesHash_whenOldPasswordMatches() {
        User user = sampleUser(1L, "alex@acme.io", "old-hash", Role.ADMIN);
        when(userDao.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPass123!", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("NewPass123!", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("NewPass123!")).thenReturn("new-hash");

        userService.changePassword(1L, new ChangePasswordRequest("OldPass123!", "NewPass123!"));

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        verify(userDao).save(user);
    }

    @Test
    void changePassword_throws400_whenOldPasswordIncorrect() {
        User user = sampleUser(1L, "alex@acme.io", "old-hash", Role.ADMIN);
        when(userDao.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass!", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("WrongPass!", "NewPass123!")))
                .isInstanceOf(ApiException.class)
                .hasMessage("Current password is incorrect")
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void createUser_setsBlankPasswordHashForInvitedUser() {
        when(userDao.existsByEmail("elena@acme.io")).thenReturn(false);
        when(organisationService.getEntityById(10L)).thenReturn(sampleOrg());
        when(userDao.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 5L);
            return u;
        });

        UserResponse created = userService.createUser(10L, new CreateUserRequest("Elena", "Rossi", "Elena@Acme.io", Role.MEMBER));

        assertThat(created.email()).isEqualTo("elena@acme.io");
        assertThat(created.passwordSet()).isFalse();
    }
}
