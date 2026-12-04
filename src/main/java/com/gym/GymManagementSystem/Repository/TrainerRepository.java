package com.gym.GymManagementSystem.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.Trainer;

public interface TrainerRepository extends JpaRepository<Trainer , Long> {
    @Override
    @EntityGraph(attributePaths = {"user" , "specialization"})
    List<Trainer> findAll();

    @Override
    @EntityGraph(attributePaths = {"user", "specialization"})
    Optional<Trainer> findById(Long id);

    @EntityGraph(attributePaths = {"user","specialization"})
    List<Trainer> findByActiveTrue();

    @EntityGraph(attributePaths = {"user" , "specialization"})
    List<Trainer> findBySpecializationId(Long specializationId);

    @EntityGraph(attributePaths = {"user" , "specialization"})
    List<Trainer> findBySpecializationIdAndActiveTrue(Long specializationId);

    boolean existsBySpecializationId(Long specializationId);
    boolean existsByCertificationNumber(String certificationNumber);
    boolean existsByCertificationNumberAndIdNot(String certificationNumber , Long id);

}
