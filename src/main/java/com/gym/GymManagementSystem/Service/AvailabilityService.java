package com.gym.GymManagementSystem.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateAvailabilityRequest;
import com.gym.GymManagementSystem.DTO.Response.AvailabilityResponse;
import com.gym.GymManagementSystem.Exception.InvalidScheduleException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ScheduleConflictException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Trainer;
import com.gym.GymManagementSystem.Model.TrainerAvailability;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.AvailabilityRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class AvailabilityService {
    private static final DateTimeFormatter  TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private final TrainerRepository trainerRepository;
    private final AvailabilityRepository availabilityRepository; 

    @Transactional
    public AvailabilityResponse addAvailability(Long id , CreateAvailabilityRequest request){
        validateId(id);
        Trainer trainer = findTrainerOrThrow(id);
        DayOfWeek day = parseDay(request.getDayOfWeek());
        LocalTime start = parseTime(request.getStartTime(),"Start time");
        LocalTime end = parseTime(request.getEndTime(),"End time");

        if (!start.isBefore(end)) {
            throw new InvalidScheduleException("Start time must be before end time!");
        }
        if (availabilityRepository.existsOverlapping(id, day, start, end)) {
            throw new ScheduleConflictException("Availability period overlaps with an existing period for this trainer!");
        }
        TrainerAvailability availability = new TrainerAvailability();
        availability.setTrainer(trainer);
        availability.setDayOfWeek(day);
        availability.setStartTime(start);
        availability.setEndTime(end);

        return buildResponse(availabilityRepository.save(availability));
    }

    @Transactional
    public List<AvailabilityResponse> getAvailability(Long trainerId ,String dayOfWeek , User currentUser){
        validateId(trainerId);
        Trainer trainer = findTrainerOrThrow(trainerId);
        if (currentUser.getRole()!= Role.ADMIN && !trainer.isActive()) {
            throw new ResourceNotFoundException("Trainer Not fond with id: "+ trainerId);
        }

        List<TrainerAvailability> list;
        if (dayOfWeek == null || dayOfWeek.isBlank()) {
            list = availabilityRepository.findByTrainerIdOrderByDayOfWeekAscStartTimeAsc(trainerId);
        }
        else{
            list = availabilityRepository.findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(trainerId, parseDay(dayOfWeek));
        }
        return list.stream()
        .sorted(Comparator.comparing(TrainerAvailability::getDayOfWeek)
                .thenComparing(TrainerAvailability::getStartTime))
        .map(this::buildResponse)
        .toList();
    }

    @Transactional
    public void deleteAvailability(Long trainerId , Long availabilityId){
        validateId(trainerId);
        findTrainerOrThrow(trainerId);
        TrainerAvailability availability = availabilityRepository.findById(availabilityId).filter
        (a-> a.getTrainer().getId().equals(trainerId)).
        orElseThrow(()-> new ResourceNotFoundException("Availability Not Found With id: " + availabilityId));
        availabilityRepository.delete(availability);
    }


    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Specialization Id must be positive number!");
        }
    }

    private Trainer findTrainerOrThrow(Long id){
        return trainerRepository.findById(id).orElseThrow(()-> new ResourceNotFoundException("Trainer Not Found with id: " + id));
    }

    private DayOfWeek parseDay(String value){
        try {
            return DayOfWeek.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ValidationException("Invalid day '" + value +"'. Use MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY or SUNDAY");
        }
    }

    private LocalTime parseTime(String value , String field){
        try {
            return LocalTime.parse(value.trim(),TIME_FORMAT);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ValidationException("Invalid " + field + " '" + value +"' Use 24 hour format HH:mm (e.g. 09:30)");
        }
    }

    private AvailabilityResponse buildResponse(TrainerAvailability availability){
        AvailabilityResponse response = new AvailabilityResponse();
        response.setId(availability.getAvailabilityId());
        response.setTrainerId(availability.getTrainer().getId());
        response.setDayOfWeek(availability.getDayOfWeek().name());
        response.setStartTime(availability.getStartTime().format(TIME_FORMAT));
        response.setEndTime(availability.getEndTime().format(TIME_FORMAT));
        response.setCreatedAt(availability.getCreatedAt());

        return  response;
    }
}
