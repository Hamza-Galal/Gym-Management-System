package com.gym.GymManagementSystem.unit;

import com.gym.GymManagementSystem.Config.AdminInitializer;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.UserRepository;
import com.gym.GymManagementSystem.Security.*;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityUnitTest {

    static final String SECRET = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OQ==";
    final UserRepository users = mock(UserRepository.class);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private JwtService jwt(long expiration) {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secret", SECRET);
        ReflectionTestUtils.setField(service, "expiration", expiration);
        return service;
    }

    @Test
    void tokenContainsUserIdAndVersion() {
        User user = TestData.user(4, Role.MEMBER);
        user.setTokenVersion(3);
        JwtService service = jwt(60_000);

        String token = service.generateToken(user);

        assertThat(service.extractUserId(token)).isEqualTo(4L);
        assertThat(service.extractTokenVersion(token)).isEqualTo(3);
    }

    @Test
    void expiredAndTamperedTokensAreRejected() {
        User user = TestData.user(4, Role.MEMBER);
        String expired = jwt(-1_000).generateToken(user);
        String valid = jwt(60_000).generateToken(user);

        assertThatThrownBy(() -> jwt(60_000).extractUserId(expired))
                .isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt(60_000).extractUserId(valid + "x"))
                .isInstanceOf(JwtException.class);
    }

    private MockHttpServletResponse filter(String token, MockFilterChain chain) throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/members/me");
        request.addHeader("Authorization", "Bearer " + token);
        var response = new MockHttpServletResponse();
        new JwtAuthenticationFilter(jwt(60_000), users, new ObjectMapper())
                .doFilter(request, response, chain);
        return response;
    }

    @Test
    void validTokenAuthenticates() throws Exception {
        User user = TestData.user(4, Role.MEMBER);
        when(users.findById(4L)).thenReturn(Optional.of(user));
        var chain = new MockFilterChain();

        filter(jwt(60_000).generateToken(user), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal())
                .isSameAs(user);
    }

    @Test
    void revokedTokenReturns401() throws Exception {
        User user = TestData.user(4, Role.MEMBER);
        String token = jwt(60_000).generateToken(user);
        user.setTokenVersion(1);
        when(users.findById(4L)).thenReturn(Optional.of(user));
        var chain = new MockFilterChain();

        assertThat(filter(token, chain).getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void userDetailsExposeRoleAndStatus() {
        User user = TestData.user(1, Role.ADMIN);
        user.setActive(false);
        var details = new CustomUserDetails(user);

        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
        assertThat(details.isEnabled()).isFalse();
    }

    private void runInitializer(String email, String password, PasswordEncoder encoder)
            throws Exception {
        AdminInitializer initializer = new AdminInitializer();
        ReflectionTestUtils.setField(initializer, "adminEmail", email);
        ReflectionTestUtils.setField(initializer, "adminPassword", password);
        initializer.initializeAdmin(users, encoder).run();
    }

    @Test
    void initializerCreatesAdmin() throws Exception {
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(users.findByEmail("admin@gym.com")).thenReturn(Optional.empty());

        runInitializer(" ADMIN@gym.com ", "Password123!", encoder);

        verify(users).save(argThat(u -> u.getRole() == Role.ADMIN));
    }

    @Test
    void initializerRejectsShortPassword() {
        assertThatThrownBy(() -> runInitializer("a@gym.com", "short", mock(PasswordEncoder.class)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void initializerRejectsNonAdminEmail() {
        when(users.findByEmail("a@gym.com"))
                .thenReturn(Optional.of(TestData.user(1, Role.MEMBER)));

        assertThatThrownBy(() -> runInitializer("a@gym.com", "Password123!",
                mock(PasswordEncoder.class)))
                .isInstanceOf(IllegalStateException.class);
    }
}