package com.gym.GymManagementSystem.Service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreatePrescriptionRequest;
import com.gym.GymManagementSystem.DTO.Request.ExerciseItemRequest;
import com.gym.GymManagementSystem.DTO.Response.PrescriptionResponse;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.TrainingRecord;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.WorkoutPrescription;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.PrescriptionRepository;
import com.gym.GymManagementSystem.Repository.TrainingRecordRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class PrescriptionService {
        private final PrescriptionRepository prescriptionRepository;
    private final TrainingRecordRepository recordRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public List<PrescriptionResponse> create(Long recordId, CreatePrescriptionRequest request, User user) {
        TrainingRecord record = findRecord(recordId);
        if (user.getRole() != Role.ADMIN && !isSessionTrainer(record, user)) {
            throw new ResourceAccessDeniedException("Only the session trainer can add prescriptions");
        }

        List<WorkoutPrescription> items = request.getPrescriptions().stream()
                .map(item -> toEntity(item, record))
                .toList();
        return prescriptionRepository.saveAll(items).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getByRecord(Long recordId, User user) {
        TrainingRecord record = findRecord(recordId);
        boolean isOwnMember = record.getSession().getMember().getUser().getId().equals(user.getId());
        if (user.getRole() != Role.ADMIN && !isOwnMember && !isSessionTrainer(record, user)) {
            throw new ResourceAccessDeniedException("You cannot view these prescriptions");
        }
        return prescriptionRepository.findByTrainingRecordIdOrderByIdAsc(recordId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PrescriptionResponse> getByMember(Long memberId, User user) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member Not Found with id: " + memberId));

        if (user.getRole() == Role.MEMBER && !member.getUser().getId().equals(user.getId())) {
            throw new ResourceAccessDeniedException("You can only view your own prescriptions");
        }
        return prescriptionRepository.findByTrainingRecordMemberIdOrderByCreatedAtDescIdAsc(memberId)
                .stream()
                .filter(p -> user.getRole() != Role.TRAINER
                        || isSessionTrainer(p.getTrainingRecord(), user))
                .map(this::toResponse)
                .toList();
    }

    private TrainingRecord findRecord(Long recordId) {
        return recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Training Record Not Found with id: " + recordId));
    }

    private boolean isSessionTrainer(TrainingRecord record, User user) {
        return record.getSession().getTrainer().getUser().getId().equals(user.getId());
    }

    private WorkoutPrescription toEntity(ExerciseItemRequest item, TrainingRecord record) {
        WorkoutPrescription prescription = new WorkoutPrescription();
        prescription.setTrainingRecord(record);
        prescription.setExerciseName(item.getExerciseName().trim());
        prescription.setSets(item.getSets());
        prescription.setRepetitions(item.getRepetitions());
        prescription.setNotes(item.getNotes());
        return prescription;
    }

    private PrescriptionResponse toResponse(WorkoutPrescription p) {
        PrescriptionResponse response = new PrescriptionResponse();
        response.setId(p.getId());
        response.setTrainingRecordId(p.getTrainingRecord().getId());
        response.setExerciseName(p.getExerciseName());
        response.setSets(p.getSets());
        response.setRepetitions(p.getRepetitions());
        response.setNotes(p.getNotes());
        response.setCreatedAt(p.getCreatedAt());
        return response;
    }
}
