package com.gym.GymManagementSystem.unit;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gym.GymManagementSystem.DTO.Request.LoginRequest;
import com.gym.GymManagementSystem.Exception.AccountDisabledException;
import com.gym.GymManagementSystem.Exception.InvalidCredentialsException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;
import com.gym.GymManagementSystem.Repository.UserRepository;
import com.gym.GymManagementSystem.Security.JwtService;
import com.gym.GymManagementSystem.Service.AuthenticationService;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {
    @Mock UserRepository users;
    @Mock MemberRepository members;
    @Mock PasswordEncoder encoder;
    @Mock TrainerRepository trainers;
    @Mock JwtService jwt;
    AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService(users, members, encoder, trainers, jwt);
    }

    private LoginRequest request(String email) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setPassword("secret123");
        return r;
    }

    @Test
    void loginNormalizesEmailAndReturnsTokenAndMemberId() {
        User user = TestData.user(1, Role.MEMBER);
        when(users.findByEmail("user1@gym.com")).thenReturn(Optional.of(user));
        when(encoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwt.generateToken(user)).thenReturn("token");
        when(members.findIdByUserId(1L)).thenReturn(Optional.of(7L));

        var response = service.login(request("  USER1@GYM.COM "));

        assertThat(response.getToken()).isEqualTo("token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getMemberId()).isEqualTo(7L);
        assertThat(response.getTrainerId()).isNull();
    }

    @Test
    void unknownEmailIsRejected() {
        when(users.findByEmail("x@gym.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(request("x@gym.com")))
                .isInstanceOf(InvalidCredentialsException.class);
        verifyNoInteractions(jwt);
    }

    @Test
    void wrongPasswordIsRejected() {
        when(users.findByEmail("user1@gym.com"))
                .thenReturn(Optional.of(TestData.user(1, Role.MEMBER)));
        when(encoder.matches("secret123", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> service.login(request("user1@gym.com")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void disabledAccountCannotLogin() {
        User user = TestData.user(1, Role.MEMBER);
        user.setActive(false);
        when(users.findByEmail("user1@gym.com")).thenReturn(Optional.of(user));
        when(encoder.matches("secret123", "hashed")).thenReturn(true);

        assertThatThrownBy(() -> service.login(request("user1@gym.com")))
                .isInstanceOf(AccountDisabledException.class);
        verifyNoInteractions(jwt);
    }

    @Test
    void meForTrainerWithoutProfileFails() {
        when(trainers.findIdByUserId(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.me(TestData.user(3, Role.TRAINER)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
