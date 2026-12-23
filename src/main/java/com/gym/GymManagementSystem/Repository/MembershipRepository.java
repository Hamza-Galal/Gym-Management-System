package com.gym.GymManagementSystem.Repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gym.GymManagementSystem.Model.Membership;

public interface MembershipRepository extends JpaRepository<Membership, Long> {
    List<Membership> findByMemberIdOrderByStartDateDesc(Long memberId);

    @Query("""
            SELECT COUNT(m) > 0 FROM Membership m
            WHERE m.member.id = :memberId
              AND m.startDate <= :to
              AND m.endDate >= :from
            """)
    boolean existsOverlapping(@Param("memberId") Long memberId,
                              @Param("from") LocalDate from,
                              @Param("to") LocalDate to);
}
