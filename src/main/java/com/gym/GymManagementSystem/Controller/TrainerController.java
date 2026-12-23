package com.gym.GymManagementSystem.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.AssignSpecializationRequest;
import com.gym.GymManagementSystem.DTO.Request.CreateTrainerRequest;
import com.gym.GymManagementSystem.DTO.Request.UpdateTrainerRequest;
import com.gym.GymManagementSystem.DTO.Response.TrainerResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Pagination.TrainerSearchCriteria;
import com.gym.GymManagementSystem.Service.TrainerService;

import jakarta.validation.Valid;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;




@RestController
@RequestMapping("/api/trainers")
public class TrainerController {
    private final TrainerService trainerService;

    public TrainerController(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    @PostMapping()
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> registerTrainer(@Valid @RequestBody CreateTrainerRequest request) {
        TrainerResponse response = trainerService.registerTrainer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
   @GetMapping()
    public ResponseEntity<PageResponse<TrainerResponse>> getAllTrainers(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String specialization,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size,
        @RequestParam(required = false) String sort,
        @AuthenticationPrincipal User currentUser) {
    return ResponseEntity.ok(trainerService.getAllTrainers(
            new TrainerSearchCriteria(name, specialization), page, size, sort, currentUser));
}

    @GetMapping("/{id}")
    public ResponseEntity<TrainerResponse> getTrainerById(@PathVariable Long id , @AuthenticationPrincipal User currentUser ) {
        return ResponseEntity.ok(trainerService.getTrainerById(id, currentUser));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> updateTrainer(@PathVariable Long id,
        @Valid @RequestBody UpdateTrainerRequest request) {
        return ResponseEntity.ok(trainerService.updateTrainer(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateTrainer(@PathVariable Long id , @AuthenticationPrincipal User currentUser){
        trainerService.deactivateTrainer(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> reactivateTrainer(@PathVariable Long id){
        return ResponseEntity.ok(trainerService.reactivateTrainer(id));
    }
    
    @PutMapping("/{id}/specialization")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TrainerResponse> assignSpecialization (@PathVariable Long id,@Valid @RequestBody AssignSpecializationRequest request) {    
        return ResponseEntity.ok(trainerService.assignSpecialization(id, request));
    }

}
