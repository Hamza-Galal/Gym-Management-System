package com.gym.GymManagementSystem.unit;
import com.gym.GymManagementSystem.DTO.Request.CreateTrainerRequest;
import com.gym.GymManagementSystem.Exception.*;
import com.gym.GymManagementSystem.Model.Trainer;
import com.gym.GymManagementSystem.Model.Enums.*;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Repository.*;
import com.gym.GymManagementSystem.Service.TrainerService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock TrainerRepository trainers;
    @Mock SessionRepository sessions;
    @Mock UserRepository users;
    @Mock SpecializationRepository specializations;
    @Mock PasswordEncoder encoder;
    @Mock PaginationValidator pagination;
    TrainerService service;

    @BeforeEach
    void setUp() {
        service = new TrainerService(trainers, sessions, users,
                specializations, encoder, pagination);
    }

    private CreateTrainerRequest request() {
        CreateTrainerRequest r = new CreateTrainerRequest();
        r.setFirstName("Omar");
        r.setLastName("Adel");
        r.setEmail("OMAR@gym.com");
        r.setPassword("Password123!");
        r.setPhoneNumber("01112345678");
        r.setGender(Gender.MALE);
        r.setDateOfBirth(LocalDate.of(1990, 1, 1));
        r.setCertificationNumber(" abc-1 ");
        r.setSessionFee(new BigDecimal("250"));
        r.setExperienceYears(4);
        return r;
    }

    @Test
    void registrationNormalizesData() {
        when(encoder.encode(any())).thenReturn("hashed");
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
        when(trainers.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = service.registerTrainer(request());

        assertThat(response.getEmail()).isEqualTo("omar@gym.com");
        assertThat(response.getCertificationNumber()).isEqualTo("ABC-1");
        assertThat(response.getSessionFee().scale()).isEqualTo(2);
    }

    @Test
    void duplicateCertificationIsRejected() {
        when(trainers.existsByCertificationNumber("ABC-1")).thenReturn(true);

        assertThatThrownBy(() -> service.registerTrainer(request()))
                .isInstanceOf(DuplicateResourceException.class);
        verify(users, never()).save(any());
    }

    @Test
    void privateDataIsHiddenFromMembers() {
        when(trainers.findById(1L)).thenReturn(Optional.of(TestData.trainer(1, 20)));

        var response = service.getTrainerById(1L, TestData.user(10, Role.MEMBER));

        assertThat(response.getEmail()).isNull();
        assertThat(response.getPhoneNumber()).isNull();
        assertThat(response.getCertificationNumber()).isNull();
    }

    @Test
    void inactiveTrainerIsHiddenFromMembers() {
        Trainer trainer = TestData.trainer(1, 20);
        trainer.setActive(false);
        when(trainers.findById(1L)).thenReturn(Optional.of(trainer));

        assertThatThrownBy(() -> service.getTrainerById(1L, TestData.user(10, Role.MEMBER)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cannotDeactivateTrainerWithUpcomingSessions() {
        when(trainers.findById(1L)).thenReturn(Optional.of(TestData.trainer(1, 20)));
        when(sessions.existsByTrainerIdAndStatusInAndEndTimeAfter(eq(1L), anyCollection(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.deactivateTrainer(1L))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deactivationRevokesTokens() {
        Trainer trainer = TestData.trainer(1, 20);
        when(trainers.findById(1L)).thenReturn(Optional.of(trainer));

        service.deactivateTrainer(1L);

        assertThat(trainer.isActive()).isFalse();
        assertThat(trainer.getUser().getTokenVersion()).isEqualTo(1);
    }
}