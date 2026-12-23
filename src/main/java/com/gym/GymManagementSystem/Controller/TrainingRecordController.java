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

import com.gym.GymManagementSystem.DTO.Request.CreateTrainingRecordRequest;
import com.gym.GymManagementSystem.DTO.Response.TrainingRecordResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.TrainingRecordService;

@RestController
@RequestMapping("/api")
public class TrainingRecordController {
    private final TrainingRecordService service;

    

    public TrainingRecordController(TrainingRecordService service) {
        this.service = service;
    }

    @PostMapping("/sessions/{sessionId}/training-record")
    public ResponseEntity<TrainingRecordResponse> create(
            @PathVariable Long sessionId,
            @RequestBody(required = false) CreateTrainingRecordRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(sessionId, request, user));
    }

    @GetMapping("/members/{memberId}/training-records")
    public ResponseEntity<List<TrainingRecordResponse>> getByMember(
            @PathVariable Long memberId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getByMember(memberId, user));
    }

    @GetMapping("/training-records/{id}")
    public ResponseEntity<TrainingRecordResponse> getById(
            @PathVariable Long id, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getById(id, user));
    }
}
