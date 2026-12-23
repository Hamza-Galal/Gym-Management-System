package com.gym.GymManagementSystem.Service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateTrainingRecordRequest;
import com.gym.GymManagementSystem.DTO.Response.TrainingRecordResponse;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.InvalidStatusTransitionException;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.TrainingRecord;
import com.gym.GymManagementSystem.Model.TrainingSession;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.SessionRepository;
import com.gym.GymManagementSystem.Repository.TrainingRecordRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class TrainingRecordService {
private final TrainingRecordRepository recordRepository;
    private final SessionRepository sessionRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public TrainingRecordResponse create(Long sessionId, CreateTrainingRecordRequest request, User user) {
        TrainingSession session = sessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Session Not Found with id: " + sessionId));

        if (user.getRole() != Role.ADMIN && !isSessionTrainer(session, user)) {
            throw new ResourceAccessDeniedException("Only the session trainer can add a record");
        }
        if (session.getStatus() != SessionStatus.COMPLETED) {
            throw new InvalidStatusTransitionException(
                    "Session must be COMPLETED, but it is " + session.getStatus());
        }
        if (recordRepository.existsBySessionId(sessionId)) {
            throw new DuplicateResourceException("A record already exists for this session");
        }
        validate(request);

        TrainingRecord record = new TrainingRecord();
        record.setSession(session);
        record.setMemberId(session.getMember().getId());
        record.setTrainerId(session.getTrainer().getId());
        record.setSummary(request.getSummary().trim());
        record.setProgressNotes(request.getProgressNotes());
        return toResponse(recordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public TrainingRecordResponse getById(Long id, User user) {
        TrainingRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Training Record Not Found with id: " + id));

        TrainingSession session = record.getSession();
        boolean isOwnMember = session.getMember().getUser().getId().equals(user.getId());
        if (user.getRole() != Role.ADMIN && !isOwnMember && !isSessionTrainer(session, user)) {
            throw new ResourceAccessDeniedException("You cannot view this training record");
        }
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<TrainingRecordResponse> getByMember(Long memberId, User user) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member Not Found with id: " + memberId));

        if (user.getRole() == Role.MEMBER && !member.getUser().getId().equals(user.getId())) {
            throw new ResourceAccessDeniedException("You can only view your own records");
        }
        return recordRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId).stream()
                .filter(r -> user.getRole() != Role.TRAINER
                        || isSessionTrainer(r.getSession(), user))
                .map(this::toResponse)
                .toList();
    }

    private boolean isSessionTrainer(TrainingSession session, User user) {
        return session.getTrainer().getUser().getId().equals(user.getId());
    }

    private void validate(CreateTrainingRecordRequest request) {
        if (request == null || request.getSummary() == null || request.getSummary().isBlank()) {
            throw new ValidationException("Summary is required!");
        }
        if (request.getSummary().trim().length() > 1000) {
            throw new ValidationException("Summary must not exceed 1000 characters");
        }
        if (request.getProgressNotes() != null && request.getProgressNotes().length() > 2000) {
            throw new ValidationException("Progress notes must not exceed 2000 characters");
        }
    }

    private TrainingRecordResponse toResponse(TrainingRecord r) {
        TrainingRecordResponse response = new TrainingRecordResponse();
        response.setId(r.getId());
        response.setSessionId(r.getSession().getId());
        response.setMemberId(r.getMemberId());
        response.setTrainerId(r.getTrainerId());
        response.setSummary(r.getSummary());
        response.setProgressNotes(r.getProgressNotes());
        response.setCreatedAt(r.getCreatedAt());
        response.setUpdatedAt(r.getUpdatedAt());
        return  response;
    }
}
