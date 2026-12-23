package com.gym.GymManagementSystem.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateSessionRequest;
import com.gym.GymManagementSystem.DTO.Response.SessionResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.CancellationNotAllowedException;
import com.gym.GymManagementSystem.Exception.InvalidSessionTimeException;
import com.gym.GymManagementSystem.Exception.InvalidStatusTransitionException;
import com.gym.GymManagementSystem.Exception.MemberShipRequiredException;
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
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Pagination.PaginationParams;
import com.gym.GymManagementSystem.Pagination.PaginationValidator;
import com.gym.GymManagementSystem.Pagination.SortParams;
import com.gym.GymManagementSystem.Pagination.SortWhiteLists;
import com.gym.GymManagementSystem.Repository.AvailabilityRepository;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.MembershipRepository;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SessionService {
    private static final String TRAINER_CONFLICT = "Trainer already has a session at that time";
    private static final String MEMBER_CONFLICT = "Member already has a session at that time";
    private final Clock clock;
    private final SessionRepository sessionRepository;
    private final MemberRepository memberRepository;
    private final TrainerRepository trainerRepository;
    private final AvailabilityRepository availabilityRepository;
    private final MembershipRepository membershipRepository;
    private final PaginationValidator paginationValidator;

    private static final Map<SessionStatus, Set<SessionStatus>> TRANSITIONS = Map.of(
        SessionStatus.SCHEDULED, Set.of(SessionStatus.CONFIRMED, SessionStatus.CANCELLED),
        SessionStatus.CONFIRMED, Set.of(SessionStatus.CANCELLED, SessionStatus.COMPLETED,
                SessionStatus.NO_SHOW));
    @Value("${gym.session.cancellation-window-hours:2}")
    private long cancellationWindowHours;

    public record AvailableSlot(LocalDateTime startTime, LocalDateTime endTime) {}
    @Value("${gym.session.duration-minutes:60}")
    private long sessionDurationMinutes;

    @Transactional
    public SessionResponse bookSession(CreateSessionRequest request, User currentUser) {
        
        validateId(request.getTrainerId(), "Trainer id");
        LocalDateTime start = parseDateTime(request.getStartTime(), "Start time");
        LocalDateTime end = parseDateTime(request.getEndTime(), "End time");
        if (!start.isBefore(end)) {
            throw new ValidationException("Start time must be before end time!");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new ValidationException("Session must start and end on the same day!");
        }
        if (!end.equals(start.plusMinutes(sessionDurationMinutes))) {
             throw new ValidationException("Session must last " + sessionDurationMinutes + " minutes");
        }
        Long memberId;
        if (currentUser.getRole() == Role.ADMIN) {
         memberId = request.getMemberId();
         validateId(memberId, "Member id");
        }       
        else if (currentUser.getRole() == Role.MEMBER) {
             memberId = memberRepository.findIdByUserId(currentUser.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Member profile not found"));
        }       
        else {
        throw new ResourceAccessDeniedException("Only members and admins can book sessions");
    }

    Member member = memberRepository.findByIdForUpdate(memberId)
        .orElseThrow(() -> new ResourceNotFoundException("Member Not Found with id: " + memberId));
        Trainer trainer = trainerRepository.findByIdForUpdate(request.getTrainerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Trainer Not Found with id: " + request.getTrainerId()));
        
        if (!member.isActive() || !trainer.isActive()) {
         throw new BusinessRuleException("Member and trainer must both be active");
        }
                    
        if (!start.isAfter(LocalDateTime.now(clock))) {
     throw new InvalidSessionTimeException("Session start time must be in the future!");
    }   
        LocalDate sessionDate = start.toLocalDate();
        if (!membershipRepository.existsOverlapping(member.getId(), sessionDate, sessionDate)) {
        throw new MemberShipRequiredException(
            "Member has no active membership covering " + sessionDate);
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
        session.setFee(trainer.getSessionFee());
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

   @Transactional(readOnly = true)
    public PageResponse<SessionResponse> getAllSessions(String status, String startDate, String endDate,
                                                    Integer page, Integer size, String sort,
                                                    User currentUser) {
    if (currentUser.getRole() != Role.ADMIN) {
        throw new ResourceAccessDeniedException("Only admins can view all sessions!");
    }
    SessionFilter f = parseFilter(status, startDate, endDate);
    PaginationParams params = paginationValidator.validate(page, size);
    Sort order = SortParams.parse(sort, SortWhiteLists.SESSIONS, Sort.by("startTime", "id"));

    var result = sessionRepository.search(f.statuses(), f.from(), f.to(), params.toPageable(order));
    return PageResponse.from(result, params, this::buildResponse);
}

@Transactional(readOnly = true)
public List<SessionResponse> getMemberSessions(Long memberId, String status, String startDate,
                                               String endDate, User currentUser) {
    validateId(memberId, "Member id");
    SessionFilter f = parseFilter(status, startDate, endDate);

    Member member = memberRepository.findById(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Member Not found with id: " + memberId));

    boolean isAdmin = currentUser.getRole() == Role.ADMIN;
    boolean isOwner = member.getUser().getId().equals(currentUser.getId());
    if (!isAdmin && !isOwner) {
        throw new ResourceAccessDeniedException("You can only view your own sessions!");
    }
    return toResponses(sessionRepository.searchByMember(memberId, f.statuses(), f.from(), f.to()));
}

@Transactional(readOnly = true)
public List<SessionResponse> getTrainerSessions(Long trainerId, String status, String startDate,
                                                String endDate, User currentUser) {
    validateId(trainerId, "Trainer id");
    SessionFilter f = parseFilter(status, startDate, endDate);

    Trainer trainer = trainerRepository.findById(trainerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trainer Not found with id: " + trainerId));

    boolean isAdmin = currentUser.getRole() == Role.ADMIN;
    boolean isOwner = trainer.getUser().getId().equals(currentUser.getId());
    if (!isAdmin && !isOwner) {
        throw new ResourceAccessDeniedException("You can only view your own sessions!");
    }
    return toResponses(sessionRepository.searchByTrainer(trainerId, f.statuses(), f.from(), f.to()));
}

@Transactional
public SessionResponse changeStatus(Long id, SessionStatus target, User currentUser) {
    validateId(id, "Session id");
    TrainingSession session = sessionRepository.findByIdForUpdate(id)
            .orElseThrow(() -> new ResourceNotFoundException("Session Not Found with id: " + id));

    checkPermission(session, target, currentUser);

    SessionStatus current = session.getStatus();
    String message = "Cannot change session status from " + current + " to " + target;
    if (!TRANSITIONS.getOrDefault(current, Set.of()).contains(target)) {
        throw new InvalidStatusTransitionException(message);
    }

    LocalDateTime now = LocalDateTime.now(clock);
    boolean needsStart = target == SessionStatus.COMPLETED || target == SessionStatus.NO_SHOW;
    if (needsStart && now.isBefore(session.getStartTime())) {
        throw new InvalidStatusTransitionException(message + " before the session has started");
    }
    if (target == SessionStatus.CANCELLED && currentUser.getRole() == Role.MEMBER
            && now.isAfter(session.getStartTime().minusHours(cancellationWindowHours))) {
        throw new CancellationNotAllowedException("Sessions can only be cancelled at least "
                + cancellationWindowHours + " hours before the start time");
    }

    session.setStatus(target);
    if (target == SessionStatus.CONFIRMED) {
        session.setConfirmedAt(now);
    } else if (target == SessionStatus.COMPLETED) {
        session.setCompletedAt(now);
    } else if (target == SessionStatus.CANCELLED) {
        session.setCancelledAt(now);
        session.setCancelledByUserId(currentUser.getId());
    }
    return buildResponse(sessionRepository.saveAndFlush(session));
}


@Transactional(readOnly = true)
public List<AvailableSlot> getAvailableSlots(Long trainerId, String dateText) {
    validateId(trainerId, "Trainer id");
    LocalDate date = parseDate(dateText, "Date");
    if (date == null) {
        throw new ValidationException("Date is required! Use format yyyy-MM-dd");
    }

    Trainer trainer = trainerRepository.findById(trainerId)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Trainer Not Found with id: " + trainerId));

    LocalDateTime now = LocalDateTime.now(clock);
    if (date.isBefore(now.toLocalDate())) {
        throw new InvalidSessionTimeException("Date must not be in the past!");
    }
    if (!trainer.isActive()) {
        return List.of();   
    }

    List<TrainingSession> booked = sessionRepository.findActiveByTrainerAndDay(
            trainerId, date.atStartOfDay(), date.plusDays(1).atStartOfDay(),
            SessionStatus.CANCELLED);

    List<AvailableSlot> slots = new ArrayList<>();
    for (TrainerAvailability window : availabilityRepository
            .findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(trainerId, date.getDayOfWeek())) {

        LocalDateTime start = date.atTime(window.getStartTime());
        LocalDateTime windowEnd = date.atTime(window.getEndTime());

        while (!start.plusMinutes(sessionDurationMinutes).isAfter(windowEnd)) {
            LocalDateTime slotStart = start;
            LocalDateTime slotEnd = start.plusMinutes(sessionDurationMinutes);

            boolean taken = booked.stream().anyMatch(s ->
                    s.getStartTime().isBefore(slotEnd) && slotStart.isBefore(s.getEndTime()));

            if (!taken && slotStart.isAfter(now)) {
                slots.add(new AvailableSlot(slotStart, slotEnd));
            }
            start = slotEnd;
        }
    }
    return slots;
}
private record SessionFilter(Collection<SessionStatus> statuses, LocalDateTime from, LocalDateTime to) {}

private SessionFilter parseFilter(String status, String startDate, String endDate) {
    Collection<SessionStatus> statuses = Arrays.asList(SessionStatus.values());
    if (status != null && !status.isBlank()) {
        try {
            statuses = List.of(SessionStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            String allowed = Arrays.stream(SessionStatus.values())
        .map(sessionStatus -> String.valueOf(sessionStatus))
        .collect(Collectors.joining(", "));
            throw new ValidationException("Invalid status '" + status + "'. Allowed values: " + allowed);
        }
    }

    LocalDate start = parseDate(startDate, "Start date");
    LocalDate end = parseDate(endDate, "End date");
    if (start != null && end != null && start.isAfter(end)) {
        throw new ValidationException("Start date must not be after end date!");
    }

    LocalDateTime from = start != null ? start.atStartOfDay() : LocalDateTime.of(1900, 1, 1, 0, 0);
    LocalDateTime to = end != null ? end.plusDays(1).atStartOfDay() : LocalDateTime.of(9999, 1, 1, 0, 0);
    return new SessionFilter(statuses, from, to);
}

    private LocalDate parseDate(String value, String field) {
    if (value == null || value.isBlank()) {
        return null;
    }
    try {
        return LocalDate.parse(value.trim());
    } catch (DateTimeParseException e) {
        throw new ValidationException("Invalid " + field + " '" + value
                + "'. Use format yyyy-MM-dd (e.g. 2026-12-14)");
    }
}

    private List<SessionResponse> toResponses(List<TrainingSession> sessions) {
        return sessions.stream().map(this::buildResponse).toList();
}
    
    private boolean isWithinWorkingHours(Long trainerId, LocalDateTime start, LocalDateTime end) {
        List<TrainerAvailability> windows = availabilityRepository
                .findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(trainerId, start.getDayOfWeek());

        LocalTime covered = start.toLocalTime();
        LocalTime target = end.toLocalTime();
        for (TrainerAvailability window : windows) {
            if (window.getStartTime().isAfter(covered)) {
                break; 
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
        User memberUser = session.getMember().getUser();
        User trainerUser = session.getTrainer().getUser();
        response.setId(session.getId());
        response.setMemberId(session.getMember().getId());
        response.setMemberName(memberUser.getFirstName() + " " + memberUser.getLastName());
        response.setTrainerId(session.getTrainer().getId());
        response.setTrainerName(trainerUser.getFirstName() + " " + trainerUser.getLastName());
        response.setStartTime(session.getStartTime());
        response.setEndTime(session.getEndTime());
        response.setFee(session.getFee());
        response.setStatus(session.getStatus().name());
        response.setCreatedAt(session.getCreatedAt());
        response.setUpdatedAt(session.getUpdatedAt());
        return response;
    }

    private void checkPermission(TrainingSession session, SessionStatus target, User user) {
    boolean isAdmin = user.getRole() == Role.ADMIN;
    boolean isTrainer = session.getTrainer().getUser().getId().equals(user.getId());
    boolean isMember = session.getMember().getUser().getId().equals(user.getId());

    boolean allowed = switch (target) {
        case CONFIRMED -> isAdmin || isTrainer;
        case CANCELLED -> isAdmin || isMember;
        case COMPLETED, NO_SHOW -> isTrainer;
        case SCHEDULED -> false;
    };
    if (!allowed) {
        throw new ResourceAccessDeniedException("You are not allowed to perform this status change");
    }
}
}