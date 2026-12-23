package com.gym.GymManagementSystem.unit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.*;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gym.GymManagementSystem.DTO.Request.CreateMemberRequest;
import com.gym.GymManagementSystem.DTO.Request.UpdateMemberRequest;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Gender;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.UserRepository;
import com.gym.GymManagementSystem.Service.MemberService;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {
    @Mock MemberRepository members;
    @Mock UserRepository users;
    @Mock SessionRepository sessions;
    @Mock PasswordEncoder encoder;
    @Mock PaginationValidator pagination;
    MemberService service;

    @BeforeEach
    void setUp() {
        service = new MemberService(members, users, sessions, encoder, pagination);
    }

    private CreateMemberRequest request(String phone) {
        CreateMemberRequest r = new CreateMemberRequest();
        r.setFirstName(" Mona ");
        r.setLastName(" Ali ");
        r.setEmail(" MONA@Gym.com ");
        r.setPassword("Password123!");
        r.setPhoneNumber(phone);
        r.setGender(Gender.FEMALE);
        r.setDateOfBirth(LocalDate.of(2000, 1, 1));
        return r;
    }

    @ParameterizedTest
    @ValueSource(strings = {"01012345678", "+201012345678", "00201012345678", "010-1234 5678"})
    void registrationNormalizesInputAndEncodesPassword(String phone) {
        when(encoder.encode("Password123!")).thenReturn("hashed");
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
            when(members.save(any())).thenAnswer(i -> {
            Member member = i.getArgument(0);
            member.setId(1L);   
            return member;
        });

        service.registerMember(request(phone));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getFirstName()).isEqualTo("Mona");
        assertThat(saved.getValue().getEmail()).isEqualTo("mona@gym.com");
        assertThat(saved.getValue().getPhoneNumber()).isEqualTo("+201012345678");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.MEMBER);
    }

    @Test
    void duplicateEmailIsRejected() {
        when(users.existsByEmail("mona@gym.com")).thenReturn(true);

        assertThatThrownBy(() -> service.registerMember(request("01012345678")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(users, never()).save(any());
    }

    @Test
    void duplicatePhoneIsRejected() {
        when(users.existsByPhoneNumber("+201012345678")).thenReturn(true);

        assertThatThrownBy(() -> service.registerMember(request("01012345678")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void passwordOver72BytesIsRejected() {
        CreateMemberRequest r = request("01012345678");
        r.setPassword("é".repeat(37)); // 74 bytes

        assertThatThrownBy(() -> service.registerMember(r))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void otherMemberCannotViewProfile() {
        when(members.findById(1L)).thenReturn(Optional.of(TestData.member(1, 10)));

        assertThatThrownBy(() -> service.getMemberById(1L, TestData.user(99, Role.MEMBER)))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }

    @Test
    void updateRejectsEmailUsedByAnotherUser() {
        Member member = TestData.member(1, 10);
        when(members.findById(1L)).thenReturn(Optional.of(member));
        when(users.existsByEmailAndIdNot("a@gym.com", 10L)).thenReturn(true);
        var update = new UpdateMemberRequest("A", "B", "a@gym.com", "01012345678");

        assertThatThrownBy(() -> service.updateMember(1L, update, member.getUser()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void deactivationDisablesUserAndRevokesTokens() {
        Member member = TestData.member(1, 10);
        when(members.findById(1L)).thenReturn(Optional.of(member));

        service.deactivateMember(1L, member.getUser());

        assertThat(member.isActive()).isFalse();
        assertThat(member.getUser().isActive()).isFalse();
        assertThat(member.getUser().getTokenVersion()).isEqualTo(1);
    }

    @Test
    void cannotDeactivateMemberWithUpcomingSessions() {
        Member member = TestData.member(1, 10);
        when(members.findById(1L)).thenReturn(Optional.of(member));
        when(sessions.existsByMemberIdAndStatusInAndEndTimeAfter(eq(1L), anyCollection(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.deactivateMember(1L, member.getUser()))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(member.isActive()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void nonPositiveIdIsRejected(long id) {
        assertThatThrownBy(() -> service.reactivateMember(id))
                .isInstanceOf(ValidationException.class);
        verifyNoInteractions(members);
    }
}
