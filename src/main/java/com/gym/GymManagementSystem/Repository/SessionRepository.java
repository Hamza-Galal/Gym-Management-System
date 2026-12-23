package com.gym.GymManagementSystem.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gym.GymManagementSystem.Model.TrainingSession;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;

import jakarta.persistence.LockModeType;

public interface SessionRepository extends JpaRepository<TrainingSession, Long> {


boolean existsByTrainerIdAndStatusInAndEndTimeAfter(Long trainerId, Collection<SessionStatus> statuses, LocalDateTime time);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM TrainingSession s WHERE s.id = :id")
  Optional<TrainingSession> findByIdForUpdate(@Param("id") Long id);
    @Override
    @EntityGraph(attributePaths = {"member.user", "trainer.user"})
    Optional<TrainingSession> findById(Long id);

    boolean existsByMemberIdAndStatusInAndEndTimeAfter(
        Long memberId, Collection<SessionStatus> statuses, LocalDateTime time);
    
    @Query("""
            SELECT COUNT(s) > 0 FROM TrainingSession s
            WHERE s.trainer.id = :trainerId
              AND s.status <> :excluded
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    boolean existsTrainerOverlap(@Param("trainerId") Long trainerId,
                                 @Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime,
                                 @Param("excluded") SessionStatus excluded);

    @Query("""
            SELECT COUNT(s) > 0 FROM TrainingSession s
            WHERE s.member.id = :memberId
              AND s.status <> :excluded
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    boolean existsMemberOverlap(@Param("memberId") Long memberId,
                                @Param("startTime") LocalDateTime startTime,
                                @Param("endTime") LocalDateTime endTime,
                                @Param("excluded") SessionStatus excluded);

    @Query("""
        SELECT s FROM TrainingSession s
        WHERE s.status IN :statuses
          AND s.startTime >= :from
          AND s.startTime < :to
        ORDER BY s.startTime ASC, s.id ASC
        """)
      List<TrainingSession> search(@Param("statuses") Collection<SessionStatus> statuses,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to);

    @Query("""
        SELECT s FROM TrainingSession s
        WHERE s.member.id = :memberId
          AND s.status IN :statuses
          AND s.startTime >= :from
          AND s.startTime < :to
        ORDER BY s.startTime ASC, s.id ASC
        """)
       List<TrainingSession> searchByMember(@Param("memberId") Long memberId,
                                     @Param("statuses") Collection<SessionStatus> statuses,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);

    @Query("""
        SELECT s FROM TrainingSession s
        WHERE s.trainer.id = :trainerId
          AND s.status IN :statuses
          AND s.startTime >= :from
          AND s.startTime < :to
        ORDER BY s.startTime ASC, s.id ASC
        """)
       List<TrainingSession> searchByTrainer(@Param("trainerId") Long trainerId,
                                      @Param("statuses") Collection<SessionStatus> statuses,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);
    
    @Query("""
        SELECT s FROM TrainingSession s
        WHERE s.trainer.id = :trainerId
          AND s.status <> :excluded
          AND s.startTime < :dayEnd
          AND s.endTime > :dayStart
        """)
List<TrainingSession> findActiveByTrainerAndDay(@Param("trainerId") Long trainerId, @Param("dayStart") LocalDateTime dayStart, @Param("dayEnd") LocalDateTime dayEnd,
  @Param("excluded") SessionStatus excluded);
  
  @Query(value = """
        SELECT s FROM TrainingSession s
        JOIN FETCH s.member m
        JOIN FETCH m.user
        JOIN FETCH s.trainer t
        JOIN FETCH t.user
        WHERE s.status IN :statuses
          AND s.startTime >= :from
          AND s.startTime < :to
        """,
       countQuery = """
        SELECT COUNT(s) FROM TrainingSession s
        WHERE s.status IN :statuses
          AND s.startTime >= :from
          AND s.startTime < :to
        """)
Page<TrainingSession> search(@Param("statuses") Collection<SessionStatus> statuses,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to,
                             Pageable pageable);

}