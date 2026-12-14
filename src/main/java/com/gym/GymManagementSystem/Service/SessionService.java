package com.gym.GymManagementSystem.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateSessionRequest;
import com.gym.GymManagementSystem.DTO.Response.SessionResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.InvalidSessionTimeException;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.SessionConflictException;
import com.gym.GymManagementSystem.Exception.TrainerUnavailableException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.Trainer;
import com.gym.GymManagementSystem.Model.TrainerAvailability;
import com.gym.GymManagementSystem.Model.TrainingSession;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;
import com.gym.GymManagementSystem.Repository.AvailabilityRepository;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class SessionService {
    private static final String TRAINER_CONFLICT = "Trainer already has a session at that time";
    private static final String MEMBER_CONFLICT = "Member already has a session at that time";

    private final SessionRepository sessionRepository;
    private final MemberRepository memberRepository;
    private final TrainerRepository trainerRepository;
    private final AvailabilityRepository availabilityRepository;

    @Transactional
    public SessionResponse bookSession(CreateSessionRequest request, User currentUser) {
        
        validateId(request.getMemberId(), "Member id");
        validateId(request.getTrainerId(), "Trainer id");
        LocalDateTime start = parseDateTime(request.getStartTime(), "Start time");
        LocalDateTime end = parseDateTime(request.getEndTime(), "End time");
        if (!start.isBefore(end)) {
            throw new ValidationException("Start time must be before end time!");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new ValidationException("Session must start and end on the same day!");
        }

        
        Member member = memberRepository.findByIdForUpdate(request.getMemberId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member Not Found with id: " + request.getMemberId()));

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        boolean isOwner = member.getUser().getId().equals(currentUser.getId());
        if (!isAdmin && !isOwner) {
            throw new ResourceAccessDeniedException("You can only book sessions for yourself");
        }

        Trainer trainer = trainerRepository.findByIdForUpdate(request.getTrainerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Trainer Not Found with id: " + request.getTrainerId()));
        
        if (!member.isActive() || !trainer.isActive()) {
         throw new BusinessRuleException("Member and trainer must both be active");
        }
                    
        if (!start.isAfter(LocalDateTime.now())) {
            throw new InvalidSessionTimeException("Session start time must be in the future!");
        }

        
        if (!isWithinWorkingHours(trainer.getId(), start, end)) {
            throw new TrainerUnavailableException(
                    "Requested time is outside the trainer's working hours");
        }

        
        if (sessionRepository.existsTrainerOverlap(trainer.getId(), start, end, SessionStatus.CANCELLED)) {
            throw new SessionConflictException(TRAINER_CONFLICT);
        }
        if (sessionRepository.existsMemberOverlap(member.getId(), start, end, SessionStatus.CANCELLED)) {
            throw new SessionConflictException(MEMBER_CONFLICT);
        }

        TrainingSession session = new TrainingSession();
        session.setMember(member);
        session.setTrainer(trainer);
        session.setStartTime(start);
        session.setEndTime(end);
        session.setStatus(SessionStatus.SCHEDULED);

        return buildResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public SessionResponse getSessionById(Long id, User currentUser) {
        validateId(id, "Session id");
        TrainingSession session = sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session Not Found with id: " + id));

        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        boolean isSessionMember = session.getMember().getUser().getId().equals(currentUser.getId());
        boolean isSessionTrainer = session.getTrainer().getUser().getId().equals(currentUser.getId());
        if (!isAdmin && !isSessionMember && !isSessionTrainer) {
            throw new ResourceAccessDeniedException("You can only view your own sessions");
        }
        return buildResponse(session);
    }

    
    private boolean isWithinWorkingHours(Long trainerId, LocalDateTime start, LocalDateTime end) {
        List<TrainerAvailability> windows = availabilityRepository
                .findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(trainerId, start.getDayOfWeek());

        LocalTime covered = start.toLocalTime();
        LocalTime target = end.toLocalTime();
        for (TrainerAvailability window : windows) {
            if (window.getStartTime().isAfter(covered)) {
                break; // gap in working hours
            }
            if (window.getEndTime().isAfter(covered)) {
                covered = window.getEndTime();
            }
            if (!covered.isBefore(target)) {
                return true;
            }
        }
        return false;
    }

    private void validateId(Long id, String field) {
        if (id == null || id <= 0) {
            throw new ValidationException(field + " must be a positive number!");
        }
    }

    private LocalDateTime parseDateTime(String value, String field) {
        try {
            return LocalDateTime.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ValidationException("Invalid " + field + " '" + value
                    + "'. Use format yyyy-MM-ddTHH:mm (e.g. 2026-12-14T10:00)");
        }
    }

    private SessionResponse buildResponse(TrainingSession session) {
        SessionResponse response = new SessionResponse();
        response.setId(session.getId());
        response.setMemberId(session.getMember().getId());
        response.setTrainerId(session.getTrainer().getId());
        response.setStartTime(session.getStartTime());
        response.setEndTime(session.getEndTime());
        response.setStatus(session.getStatus().name());
        response.setCreatedAt(session.getCreatedAt());
        return response;
    }
}