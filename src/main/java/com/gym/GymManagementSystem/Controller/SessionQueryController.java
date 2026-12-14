package com.gym.GymManagementSystem.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Response.SessionResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.SessionService;

@RestController
public class SessionQueryController {
    private final SessionService service;

    public SessionQueryController(SessionService service) {
        this.service = service;
    }

    @GetMapping("/api/sessions")
    public ResponseEntity<List<SessionResponse>> getAllSessions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(service.getAllSessions(status, startDate, endDate, currentUser));
    }

    @GetMapping("/api/members/{memberId}/sessions")
    public ResponseEntity<List<SessionResponse>> getMemberSessions(
            @PathVariable Long memberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(service.getMemberSessions(memberId, status, startDate, endDate, currentUser));
    }

    @GetMapping("/api/trainers/{trainerId}/sessions")
    public ResponseEntity<List<SessionResponse>> getTrainerSessions(
            @PathVariable Long trainerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(service.getTrainerSessions(trainerId, status, startDate, endDate, currentUser));
    }
}