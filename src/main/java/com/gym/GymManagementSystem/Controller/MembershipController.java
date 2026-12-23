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

import com.gym.GymManagementSystem.DTO.Request.PurchaseMemberShipRequest;
import com.gym.GymManagementSystem.DTO.Response.MembershipResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Service.MembershipService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/members/{memberId}/memberships")
public class MembershipController {
    private final MembershipService service;

    public MembershipController(MembershipService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MembershipResponse> purchase(
            @PathVariable Long memberId,
            @Valid @RequestBody PurchaseMemberShipRequest request,
            @AuthenticationPrincipal User user) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.purchase(memberId, request, user));
    }

    @GetMapping
    public ResponseEntity<List<MembershipResponse>> getByMember(
            @PathVariable Long memberId, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(service.getByMember(memberId, user));
    }
}
