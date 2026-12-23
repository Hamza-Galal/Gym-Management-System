package com.gym.GymManagementSystem.unit;

import com.gym.GymManagementSystem.DTO.Request.CreateSessionRequest;
import com.gym.GymManagementSystem.Exception.*;
import com.gym.GymManagementSystem.Model.*;
import com.gym.GymManagementSystem.Model.Enums.*;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Repository.*;
import com.gym.GymManagementSystem.Service.SessionService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.*;
import java.util.*;

import static com.gym.GymManagementSystem.unit.TestData.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

    @Mock SessionRepository sessions;
    @Mock MemberRepository members;
    @Mock TrainerRepository trainers;
    @Mock AvailabilityRepository availability;
    @Mock MembershipRepository memberships;
    @Mock PaginationValidator pagination;

    SessionService service;
    final Member member = TestData.member(1, 10);
    final Trainer trainer = TestData.trainer(2, 20);
    final LocalDateTime start = LocalDateTime.of(2026, 6, 8, 10, 0);
    final LocalDate day = start.toLocalDate();

    @BeforeEach
    void setUp() {
        service = new SessionService(CLOCK, sessions, members, trainers,
                availability, memberships, pagination);
        ReflectionTestUtils.setField(service, "cancellationWindowHours", 2L);
        ReflectionTestUtils.setField(service, "sessionDurationMinutes", 60L);
    }

    private CreateSessionRequest request(String from, String to) {
        CreateSessionRequest r = new CreateSessionRequest();
        r.setTrainerId(2L);
        r.setStartTime(from);
        r.setEndTime(to);
        return r;
    }

    private CreateSessionRequest validRequest() {
        return request("2026-06-08T10:00", "2026-06-08T11:00");
    }

    private void bookable() {
        lenient().when(members.findIdByUserId(10L)).thenReturn(Optional.of(1L));
        lenient().when(members.findByIdForUpdate(1L)).thenReturn(Optional.of(member));
        lenient().when(trainers.findByIdForUpdate(2L)).thenReturn(Optional.of(trainer));
        lenient().when(memberships.existsOverlapping(1L, day, day)).thenReturn(true);
        lenient().when(availability.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(2L, DayOfWeek.MONDAY))
                .thenReturn(List.of(window(trainer, "09:00", "12:00")));
        lenient().when(sessions.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void memberBooksSessionAtTrainerFee() {
        bookable();

        var response = service.bookSession(validRequest(), member.getUser());

        assertThat(response.getStatus()).isEqualTo("SCHEDULED");
        assertThat(response.getFee()).isEqualByComparingTo("250");
        assertThat(response.getStartTime()).isEqualTo(start);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-06-08T11:00, 2026-06-08T10:00",
            "2026-06-08T10:00, 2026-06-08T10:30",
            "2026-06-08T23:30, 2026-06-09T00:30",
            "bad-date,         2026-06-08T11:00"
    })
    void invalidTimesAreRejected(String from, String to) {
        assertThatThrownBy(() -> service.bookSession(request(from, to), member.getUser()))
                .isInstanceOf(ValidationException.class);
        verify(sessions, never()).save(any());
    }

    @Test
    void trainerCannotBook() {
        assertThatThrownBy(() -> service.bookSession(validRequest(), trainer.getUser()))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }

    @Test
    void pastSessionIsRejected() {
        bookable();

        assertThatThrownBy(() -> service.bookSession(
                request("2026-05-25T10:00", "2026-05-25T11:00"), member.getUser()))
                .isInstanceOf(InvalidSessionTimeException.class);
    }

    @Test
    void inactiveTrainerIsRejected() {
        bookable();
        trainer.setActive(false);

        assertThatThrownBy(() -> service.bookSession(validRequest(), member.getUser()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void membershipIsRequired() {
        bookable();
        when(memberships.existsOverlapping(1L, day, day)).thenReturn(false);

        assertThatThrownBy(() -> service.bookSession(validRequest(), member.getUser()))
                .isInstanceOf(MemberShipRequiredException.class);
    }

    @Test
    void adjacentAvailabilityWindowsAreMerged() {
        bookable();
        when(availability.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(2L, DayOfWeek.MONDAY))
                .thenReturn(List.of(window(trainer, "09:00", "10:30"),
                                    window(trainer, "10:30", "12:00")));

        assertThatCode(() -> service.bookSession(validRequest(), member.getUser()))
                .doesNotThrowAnyException();
    }

    @Test
    void gapInAvailabilityIsRejected() {
        bookable();
        when(availability.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(2L, DayOfWeek.MONDAY))
                .thenReturn(List.of(window(trainer, "09:00", "10:15"),
                                    window(trainer, "10:30", "12:00")));

        assertThatThrownBy(() -> service.bookSession(validRequest(), member.getUser()))
                .isInstanceOf(TrainerUnavailableException.class);
    }

    @Test
    void trainerOverlapIsRejected() {
        bookable();
        when(sessions.existsTrainerOverlap(2L, start, start.plusHours(1), SessionStatus.CANCELLED))
                .thenReturn(true);

        assertThatThrownBy(() -> service.bookSession(validRequest(), member.getUser()))
                .isInstanceOf(SessionConflictException.class)
                .hasMessageContaining("Trainer");
    }

    private TrainingSession stored(SessionStatus status, LocalDateTime at) {
        TrainingSession s = session(5, status, at);
        when(sessions.findByIdForUpdate(5L)).thenReturn(Optional.of(s));
        return s;
    }

    @Test
    void trainerConfirmsScheduledSession() {
        TrainingSession s = stored(SessionStatus.SCHEDULED, start);
        when(sessions.saveAndFlush(s)).thenReturn(s);

        service.changeStatus(5L, SessionStatus.CONFIRMED, s.getTrainer().getUser());

        assertThat(s.getStatus()).isEqualTo(SessionStatus.CONFIRMED);
        assertThat(s.getConfirmedAt()).isEqualTo(NOW);
    }

    @Test
    void memberCannotConfirm() {
        TrainingSession s = stored(SessionStatus.SCHEDULED, start);

        assertThatThrownBy(() -> service.changeStatus(
                5L, SessionStatus.CONFIRMED, s.getMember().getUser()))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }

    @Test
    void cancelledSessionCannotBeConfirmed() {
        TrainingSession s = stored(SessionStatus.CANCELLED, start);

        assertThatThrownBy(() -> service.changeStatus(
                5L, SessionStatus.CONFIRMED, s.getTrainer().getUser()))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void cannotCompleteBeforeStart() {
        TrainingSession s = stored(SessionStatus.CONFIRMED, start);

        assertThatThrownBy(() -> service.changeStatus(
                5L, SessionStatus.COMPLETED, s.getTrainer().getUser()))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void memberCannotCancelInsideWindow() {
        TrainingSession s = stored(SessionStatus.SCHEDULED, NOW.plusHours(1));

        assertThatThrownBy(() -> service.changeStatus(
                5L, SessionStatus.CANCELLED, s.getMember().getUser()))
                .isInstanceOf(CancellationNotAllowedException.class);
    }

    @Test
    void memberCanCancelExactlyAtWindowLimit() {
        TrainingSession s = stored(SessionStatus.SCHEDULED, NOW.plusHours(2));
        when(sessions.saveAndFlush(s)).thenReturn(s);

        service.changeStatus(5L, SessionStatus.CANCELLED, s.getMember().getUser());

        assertThat(s.getStatus()).isEqualTo(SessionStatus.CANCELLED);
        assertThat(s.getCancelledByUserId()).isEqualTo(10L);
    }

    @Test
    void availableSlotsExcludeBookedTime() {
        when(trainers.findById(2L)).thenReturn(Optional.of(trainer));
        when(sessions.findActiveByTrainerAndDay(eq(2L), any(), any(), any()))
                .thenReturn(List.of(session(5, SessionStatus.SCHEDULED, start)));
        when(availability.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(2L, DayOfWeek.MONDAY))
                .thenReturn(List.of(window(trainer, "09:00", "12:00")));

        assertThat(service.getAvailableSlots(2L, "2026-06-08"))
                .extracting(slot -> slot.startTime().getHour())
                .containsExactly(9, 11);
    }

    @Test
    void availableSlotsForTodayOnlyIncludeFutureTimes() {
        when(trainers.findById(2L)).thenReturn(Optional.of(trainer));
        when(availability.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(2L, DayOfWeek.MONDAY))
                .thenReturn(List.of(window(trainer, "08:00", "11:00")));

        assertThat(service.getAvailableSlots(2L, "2026-06-01"))
                .extracting(slot -> slot.startTime().getHour())
                .containsExactly(10);
    }

    @Test
    void onlyAdminCanListAllSessions() {
        assertThatThrownBy(() -> service.getAllSessions(
                null, null, null, null, null, null, member.getUser()))
                .isInstanceOf(ResourceAccessDeniedException.class);
    }

    @Test
    void invalidStatusFilterIsRejected() {
        assertThatThrownBy(() -> service.getMemberSessions(
                1L, "WRONG", null, null, member.getUser()))
                .isInstanceOf(ValidationException.class);
    }
}