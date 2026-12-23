package com.gym.GymManagementSystem.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.CreatePrescriptionRequest;
import com.gym.GymManagementSystem.DTO.Response.PrescriptionResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.PrescriptionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class PrescriptionController {
     private final PrescriptionService service;

    public PrescriptionController(PrescriptionService service) {
        this.service = service;
    }

    @PostMapping("/training-records/{recordId}/prescriptions")
    public ResponseEntity<List<PrescriptionResponse>> create(
            @PathVariable Long recordId,
            @Valid @RequestBody CreatePrescriptionRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(recordId, request, user));
    }

    @GetMapping("/training-records/{recordId}/prescriptions")
    public ResponseEntity<List<PrescriptionResponse>> getByRecord(
            @PathVariable Long recordId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getByRecord(recordId, user));
    }

    @GetMapping("/members/{memberId}/prescriptions")
    public ResponseEntity<List<PrescriptionResponse>> getByMember(
            @PathVariable Long memberId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getByMember(memberId, user));
    }
}
