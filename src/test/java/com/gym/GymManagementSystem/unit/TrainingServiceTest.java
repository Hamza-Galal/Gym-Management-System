package com.gym.GymManagementSystem.unit;

import com.gym.GymManagementSystem.DTO.Request.*;
import com.gym.GymManagementSystem.Exception.*;
import com.gym.GymManagementSystem.Model.*;
import com.gym.GymManagementSystem.Model.Enums.*;
import com.gym.GymManagementSystem.Repository.*;
import com.gym.GymManagementSystem.Service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static com.gym.GymManagementSystem.unit.TestData.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    @Mock TrainingRecordRepository records;
    @Mock SessionRepository sessions;
    @Mock MemberRepository members;
    @Mock PrescriptionRepository prescriptions;

    private CreateTrainingRecordRequest summary(String text) {
        CreateTrainingRecordRequest r = new CreateTrainingRecordRequest();
        r.setSummary(text);
        return r;
    }

    private TrainingSession stored(SessionStatus status) {
        TrainingSession s = session(5, status, NOW.minusDays(1));
        when(sessions.findByIdForUpdate(5L)).thenReturn(Optional.of(s));
        return s;
    }

    private TrainingRecordService recordService() {
        return new TrainingRecordService(records, sessions, members);
    }

    @Test
    void trainerCreatesRecordForCompletedSession() {
        var s = stored(SessionStatus.COMPLETED);
        when(records.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = recordService().create(5L, summary(" Good "), s.getTrainer().getUser());

        assertThat(response.getSummary()).isEqualTo("Good");
        assertThat(response.getMemberId()).isEqualTo(1L);
        assertThat(response.getTrainerId()).isEqualTo(2L);
    }

    @Test
    void recordRequiresCompletedSession() {
        var s = stored(SessionStatus.SCHEDULED);

        assertThatThrownBy(() -> recordService().create(5L, summary("x"), s.getTrainer().getUser()))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void secondRecordIsRejected() {
        var s = stored(SessionStatus.COMPLETED);
        when(records.existsBySessionId(5L)).thenReturn(true);

        assertThatThrownBy(() -> recordService().create(5L, summary("x"), s.getTrainer().getUser()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void missingBodyIsRejected() {
        var s = stored(SessionStatus.COMPLETED);

        assertThatThrownBy(() -> recordService().create(5L, null, s.getTrainer().getUser()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void longSummaryIsRejected() {
        var s = stored(SessionStatus.COMPLETED);

        assertThatThrownBy(() -> recordService()
                .create(5L, summary("a".repeat(1001)), s.getTrainer().getUser()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void trainerAddsPrescriptions() {
        TrainingRecord record = new TrainingRecord();
        record.setId(8L);
        record.setSession(session(5, SessionStatus.COMPLETED, NOW.minusDays(1)));
        when(records.findById(8L)).thenReturn(Optional.of(record));
        when(prescriptions.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));
        ExerciseItemRequest item = new ExerciseItemRequest();
        item.setExerciseName(" Squat ");
        item.setSets(3);
        item.setRepetitions(10);
        CreatePrescriptionRequest request = new CreatePrescriptionRequest();
        request.setPrescriptions(List.of(item));

        var result = new PrescriptionService(prescriptions, records, members)
                .create(8L, request, record.getSession().getTrainer().getUser());

        assertThat(result).singleElement()
                .satisfies(p -> assertThat(p.getExerciseName()).isEqualTo("Squat"));
    }

    @Test
    void strangerCannotReadPrescriptions() {
        TrainingRecord record = new TrainingRecord();
        record.setSession(session(5, SessionStatus.COMPLETED, NOW.minusDays(1)));
        when(records.findById(8L)).thenReturn(Optional.of(record));

        assertThatThrownBy(() -> new PrescriptionService(prescriptions, records, members)
                .getByRecord(8L, user(99, Role.MEMBER)))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }
}