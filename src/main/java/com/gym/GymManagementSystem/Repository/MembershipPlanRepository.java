package com.gym.GymManagementSystem.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.MembershipPlan;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan,Long> {
    boolean existsByNameIgnoreCase(String name);

    List<MembershipPlan> findByActiveTrue();
}
