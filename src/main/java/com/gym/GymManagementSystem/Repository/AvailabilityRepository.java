package com.gym.GymManagementSystem.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gym.GymManagementSystem.Model.TrainerAvailability;

public interface AvailabilityRepository extends JpaRepository<TrainerAvailability , Long> {
    List<TrainerAvailability> findByTrainerIdOrderByDayOfWeekAscStartTimeAsc(Long trainerId);
    List<TrainerAvailability> findByTrainerIdAndDayOfWeekOrderByStartTimeAsc(Long trainerId , DayOfWeek dayOfWeek);

    @Query("""
            SELECT COUNT(a) > 0 FROM TrainerAvailability a
            WHERE a.trainer.id = :trainerId
              AND a.dayOfWeek = :dayOfWeek
              AND a.startTime < :endTime
              AND a.endTime > :startTime
            """)
    boolean existsOverlapping(@Param("trainerId") Long trainerId,
                              @Param("dayOfWeek") DayOfWeek dayOfWeek,
                              @Param("startTime") LocalTime startTime,
                              @Param("endTime") LocalTime endTime);
}
