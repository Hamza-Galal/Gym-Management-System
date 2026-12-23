package com.gym.GymManagementSystem.Controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.CreateSessionRequest;
import com.gym.GymManagementSystem.DTO.Response.SessionResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.SessionStatus;
import com.gym.GymManagementSystem.Service.SessionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    public ResponseEntity<SessionResponse> bookSession(@Valid @RequestBody CreateSessionRequest request,
                                                       @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sessionService.bookSession(request, currentUser));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SessionResponse> getSession(@PathVariable Long id,
                                                      @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(sessionService.getSessionById(id, currentUser));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<SessionResponse> confirm(@PathVariable Long id,
                                               @AuthenticationPrincipal User user) {
    return ResponseEntity.ok(sessionService.changeStatus(id, SessionStatus.CONFIRMED, user));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<SessionResponse> cancel(@PathVariable Long id,
                                              @AuthenticationPrincipal User user) {
    return ResponseEntity.ok(sessionService.changeStatus(id, SessionStatus.CANCELLED, user));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<SessionResponse> complete(@PathVariable Long id,
                                                @AuthenticationPrincipal User user) {
    return ResponseEntity.ok(sessionService.changeStatus(id, SessionStatus.COMPLETED, user));
    }

    @PatchMapping("/{id}/no-show")
    public ResponseEntity<SessionResponse> noShow(@PathVariable Long id,
                                              @AuthenticationPrincipal User user) {
    return ResponseEntity.ok(sessionService.changeStatus(id, SessionStatus.NO_SHOW, user));
    }
}