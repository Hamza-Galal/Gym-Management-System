package com.gym.GymManagementSystem.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.WorkoutPrescription;

public interface PrescriptionRepository extends JpaRepository<WorkoutPrescription,Long> {
    List<WorkoutPrescription> findByTrainingRecordIdOrderByIdAsc(Long recordId);

    List<WorkoutPrescription> findByTrainingRecordMemberIdOrderByCreatedAtDescIdAsc(Long memberId);
}
