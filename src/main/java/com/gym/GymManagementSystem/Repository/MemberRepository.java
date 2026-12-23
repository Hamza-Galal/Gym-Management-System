package com.gym.GymManagementSystem.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.Member;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member , Long> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Member> findAll();

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<Member> findById(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT m.id FROM Member m WHERE m.user.id = :userId")
    Optional<Long> findIdByUserId(@Param("userId") Long userId);
}
