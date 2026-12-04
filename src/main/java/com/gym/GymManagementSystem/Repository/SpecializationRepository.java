package com.gym.GymManagementSystem.Repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.Specialization;

public interface SpecializationRepository extends JpaRepository<Specialization , Long>{
    boolean existsByNameIgnoreCase(String name);

}
