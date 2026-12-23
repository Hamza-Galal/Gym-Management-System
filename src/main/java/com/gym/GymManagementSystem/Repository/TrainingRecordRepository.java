package com.gym.GymManagementSystem.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.TrainingRecord;

public interface TrainingRecordRepository extends JpaRepository<TrainingRecord ,Long> {
    boolean existsBySessionId(Long sessionId);

    List<TrainingRecord> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);
}
