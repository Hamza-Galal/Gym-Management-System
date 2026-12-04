package com.gym.GymManagementSystem.Service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreateSpecializationRequest;
import com.gym.GymManagementSystem.DTO.Response.SpecializationResponse;
import com.gym.GymManagementSystem.DTO.Response.TrainerResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Specialization;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Repository.SpecializationRepository;
import com.gym.GymManagementSystem.Repository.TrainerRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class SpecializationService {
    private TrainerService trainerService;
    private SpecializationRepository specializationRepository;
    private TrainerRepository trainerRepository;

    @Transactional
    public SpecializationResponse createSpecialization(CreateSpecializationRequest request){
        String name = normalizeName(request.getName());
        String description = normalizeDescription(request.getDescription());

        if (specializationRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("specialization Already Exists!");
        }
        Specialization specialization = new Specialization();
        specialization.setName(name);
        specialization.setDescription(description);
        return buildResponse(specializationRepository.save(specialization));
    }

    @Transactional(readOnly = true)
    public List<SpecializationResponse> getAllSpecializations(){
        return specializationRepository.findAll().stream().map(this::buildResponse).toList();
    }

    @Transactional(readOnly = true)
    public SpecializationResponse getSpecializationById(Long id){
        validateId(id);
        return buildResponse(findSpecializationOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<TrainerResponse> getTrainersBySpecialization(Long id , User currentUser){
        validateId(id);
        findSpecializationOrThrow(id);
        return trainerService.getTrainersBySpecialization(id , currentUser);
    }

    @Transactional
    public void deleteSpecialization(Long id){
        validateId(id);
        Specialization specialization = findSpecializationOrThrow(id);
        
        if (trainerRepository.existsBySpecializationId(id)) {
            throw new BusinessRuleException("Specialization is still used by trainers and can't be deleted!");   
        }
        specializationRepository.delete(specialization);
    }

      private String normalizeName(String name) {
        return name.trim().replaceAll("\\s+", " ");
    }

    private Specialization findSpecializationOrThrow(Long id) {
        return specializationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization Not Found with id: " + id));
    }

    private void validateId(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Specialization Id must be positive number!");
        }
    }

    private SpecializationResponse buildResponse(Specialization specialization){
        SpecializationResponse response = new SpecializationResponse();
        response.setId(specialization.getId());
        response.setName(specialization.getName());
        response.setDescription(specialization.getDescription());
        response.setCreatedAt(specialization.getCreatedAt());
        return  response;
    }

    private String normalizeDescription(String description) {
    if (description == null || description.isBlank()) {
        throw new ValidationException("description is required!");
    }
    return description.trim().replaceAll("\\s+", " ");
}
}
