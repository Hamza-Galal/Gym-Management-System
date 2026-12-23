package com.gym.GymManagementSystem.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Response.SessionResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Service.SessionService;

@RestController
@RequestMapping("/api")
public class SessionQueryController {
    private final SessionService service;

    public SessionQueryController(SessionService service) {
        this.service = service;
    }

   @GetMapping("/sessions")
    public ResponseEntity<PageResponse<SessionResponse>> getAllSessions(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size,
        @RequestParam(required = false) String sort,
        @AuthenticationPrincipal User currentUser) {
    return ResponseEntity.ok(service.getAllSessions(
            status, startDate, endDate, page, size, sort, currentUser));
}

    @GetMapping("/members/{memberId}/sessions")
    public ResponseEntity<List<SessionResponse>> getMemberSessions(
            @PathVariable Long memberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(service.getMemberSessions(memberId, status, startDate, endDate, currentUser));
    }

    @GetMapping("/trainers/{trainerId}/sessions")
    public ResponseEntity<List<SessionResponse>> getTrainerSessions(
            @PathVariable Long trainerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(service.getTrainerSessions(trainerId, status, startDate, endDate, currentUser));
    }

    @GetMapping("/api/trainers/{trainerId}/available-slots")
    public ResponseEntity<List<SessionService.AvailableSlot>> getAvailableSlots(
        @PathVariable Long trainerId,
        @RequestParam(required = false) String date) {
    return ResponseEntity.ok(service.getAvailableSlots(trainerId, date));
}
}