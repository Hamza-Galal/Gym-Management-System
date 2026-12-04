package com.gym.GymManagementSystem.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.CreateSpecializationRequest;
import com.gym.GymManagementSystem.DTO.Response.SpecializationResponse;
import com.gym.GymManagementSystem.DTO.Response.TrainerResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.SpecializationService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;



@RestController
@RequestMapping("/api/specialization")
public class SpecializationController {
    private final SpecializationService service;

    public SpecializationController(SpecializationService service) {
        this.service = service;
    }

    @PostMapping()
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SpecializationResponse> createSpecialization(@Valid @RequestBody CreateSpecializationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSpecialization(request));
    }

    @GetMapping()
    public ResponseEntity<List<SpecializationResponse>> getAllSpecializations() {
        return ResponseEntity.ok(service.getAllSpecializations());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<SpecializationResponse> getSpecializationById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getSpecializationById(id));
    }
    
    @GetMapping("/{id}/trainers")
    public ResponseEntity<List<TrainerResponse>> getTrainerBySpecialization(@PathVariable Long id ,
        @AuthenticationPrincipal User currentUser){
        return ResponseEntity.ok(service.getTrainersBySpecialization(id, currentUser));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSpecialization(@PathVariable Long id){
        service.deleteSpecialization(id);
        return ResponseEntity.noContent().build();
    }
}
