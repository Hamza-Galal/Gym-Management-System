package com.gym.GymManagementSystem.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.Trainer;

public interface TrainerRepository extends JpaRepository<Trainer , Long> {
    @Override
    @EntityGraph(attributePaths = "user")
    List<Trainer> findAll();

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<Trainer> findById(Long id);

    @EntityGraph(attributePaths = "user")
    List<Trainer> findByActiveTrue();

    boolean existsByCertificationNumber(String certificationNumber);
    boolean existsByCertificationNumberAndIdNot(String certificationNumber , Long id);

}
