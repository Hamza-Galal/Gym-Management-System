package com.gym.GymManagementSystem.unit;
import com.gym.GymManagementSystem.DTO.Request.*;
import com.gym.GymManagementSystem.Exception.*;
import com.gym.GymManagementSystem.Model.*;
import com.gym.GymManagementSystem.Repository.*;
import com.gym.GymManagementSystem.Service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock TrainerRepository trainers;
    @Mock AvailabilityRepository availability;
    @Mock SpecializationRepository specializations;
    @Mock TrainerService trainerService;

    private CreateAvailabilityRequest slot(String day, String start, String end) {
        CreateAvailabilityRequest r = new CreateAvailabilityRequest();
        r.setDayOfWeek(day);
        r.setStartTime(start);
        r.setEndTime(end);
        return r;
    }

    private AvailabilityService availabilityService() {
        when(trainers.findById(2L)).thenReturn(Optional.of(TestData.trainer(2, 20)));
        return new AvailabilityService(trainers, availability);
    }

    @Test
    void availabilityIsSaved() {
        var service = availabilityService();
        when(availability.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = service.addAvailability(2L, slot("monday", "09:00", "12:00"));

        assertThat(response.getDayOfWeek()).isEqualTo("MONDAY");
        assertThat(response.getStartTime()).isEqualTo("09:00");
    }

    @ParameterizedTest
    @CsvSource({"NODAY,09:00,10:00", "MONDAY,9am,10:00", "MONDAY,09:00,25:00"})
    void badInputIsRejected(String day, String start, String end) {
        var service = availabilityService();

        assertThatThrownBy(() -> service.addAvailability(2L, slot(day, start, end)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void startMustBeBeforeEnd() {
        var service = availabilityService();

        assertThatThrownBy(() -> service.addAvailability(2L, slot("MONDAY", "12:00", "09:00")))
                .isInstanceOf(InvalidScheduleException.class);
    }

    @Test
    void overlapIsRejected() {
        var service = availabilityService();
        when(availability.existsOverlapping(eq(2L), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.addAvailability(2L, slot("MONDAY", "09:00", "10:00")))
                .isInstanceOf(ScheduleConflictException.class);
    }

    @Test
    void cannotDeleteAnotherTrainersAvailability() {
        var service = availabilityService();
        var other = TestData.window(TestData.trainer(3, 30), "09:00", "10:00");
        when(availability.findById(1L)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.deleteAvailability(2L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(availability, never()).delete(any());
    }

    @Test
    void specializationWhitespaceIsCollapsed() {
        var service = new SpecializationService(trainerService, specializations, trainers);
        CreateSpecializationRequest r = new CreateSpecializationRequest();
        r.setName("  Cross   Fit ");
        r.setDescription(" High   intensity ");
        when(specializations.save(any())).thenAnswer(i -> i.getArgument(0));

        var response = service.createSpecialization(r);

        assertThat(response.getName()).isEqualTo("Cross Fit");
        assertThat(response.getDescription()).isEqualTo("High intensity");
    }

    @Test
    void usedSpecializationCannotBeDeleted() {
        var service = new SpecializationService(trainerService, specializations, trainers);
        when(specializations.findById(1L)).thenReturn(Optional.of(new Specialization()));
        when(trainers.existsBySpecializationId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteSpecialization(1L))
                .isInstanceOf(BusinessRuleException.class);
        verify(specializations, never()).delete(any());
    }
}