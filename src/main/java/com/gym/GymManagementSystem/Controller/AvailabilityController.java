package com.gym.GymManagementSystem.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.CreateAvailabilityRequest;
import com.gym.GymManagementSystem.DTO.Response.AvailabilityResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.AvailabilityService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;



@RestController
@RequestMapping("/api/trainers/{trainerId}/availability")
public class AvailabilityController {
    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    @PostMapping()
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AvailabilityResponse> addAvaliability(@PathVariable Long trainerId ,@Valid @RequestBody CreateAvailabilityRequest request){

        return ResponseEntity.status(HttpStatus.CREATED).body(service.addAvailability(trainerId, request));
    }

    @GetMapping()
    public ResponseEntity<List<AvailabilityResponse>> getAvailability(@PathVariable Long trainerId , @RequestParam(required = false) String day, @AuthenticationPrincipal User currentUser){
        return ResponseEntity.ok(service.getAvailability(trainerId, day, currentUser));
    }

    @DeleteMapping("/{availabilityId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAvailability(@PathVariable Long trainerId , @PathVariable Long availabilityId){
        service.deleteAvailability(trainerId, availabilityId);
        return ResponseEntity.noContent().build();
    }    
    
}
