package com.gym.GymManagementSystem.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.gym.GymManagementSystem.Model.Trainer;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Trainer t WHERE t.id = :id")
    Optional<Trainer> findByIdForUpdate(@Param("id") Long id);

    @Query(value = """
        SELECT t FROM Trainer t
        JOIN FETCH t.user u
        LEFT JOIN FETCH t.specialization sp
        WHERE (:activeOnly = false OR t.active = true)
          AND LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE :name ESCAPE '!'
          AND (:specialization = '' OR LOWER(sp.name) = :specialization)
        """,
       countQuery = """
        SELECT COUNT(t) FROM Trainer t
        JOIN t.user u
        LEFT JOIN t.specialization sp
        WHERE (:activeOnly = false OR t.active = true)
          AND LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE :name ESCAPE '!'
          AND (:specialization = '' OR LOWER(sp.name) = :specialization)
        """)
Page<Trainer> search(@Param("name") String namePattern,
                     @Param("specialization") String specialization,
                     @Param("activeOnly") boolean activeOnly,
                     Pageable pageable);
  
@Query("SELECT t.id FROM Trainer t WHERE t.user.id = :userId")
Optional<Long> findIdByUserId(@Param("userId") Long userId);
}
