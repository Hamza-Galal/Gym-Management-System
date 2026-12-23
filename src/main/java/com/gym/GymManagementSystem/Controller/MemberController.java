package com.gym.GymManagementSystem.Controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.gym.GymManagementSystem.DTO.Request.CreateMemberRequest;
import com.gym.GymManagementSystem.DTO.Request.UpdateMemberRequest;
import com.gym.GymManagementSystem.DTO.Response.MemberResponse;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Pagination.MemberSearchCriteria;
import com.gym.GymManagementSystem.Pagination.PageResponse;
import com.gym.GymManagementSystem.Service.MemberService;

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
@RequestMapping("/api/members")
public class MemberController {
    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @PostMapping
    public ResponseEntity<MemberResponse> registerMember (@Valid @RequestBody CreateMemberRequest request ) {
        MemberResponse response = memberService.registerMember(request);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping()
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<MemberResponse>> getAllMembers(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Integer page,
        @RequestParam(required = false) Integer size,
        @RequestParam(required = false) String sort) {
    return ResponseEntity.ok(memberService.getAllMembers(
            new MemberSearchCriteria(name), page, size, sort));
}
    @GetMapping("/{id}")
    public ResponseEntity<MemberResponse> getMemberById(@PathVariable Long id , @AuthenticationPrincipal User currentUser) {
        
        return ResponseEntity.ok(memberService.getMemberById(id, currentUser));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<MemberResponse> updateMember(@PathVariable Long id,
         @Valid @RequestBody UpdateMemberRequest request ,
        @AuthenticationPrincipal User currentUser ) {
        return ResponseEntity.ok(memberService.updateMember(id, request, currentUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateMember(@PathVariable Long id , @AuthenticationPrincipal User currentUser){
        memberService.deactivateMember(id,currentUser);
        return ResponseEntity.noContent().build();
    }
    
    @PatchMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MemberResponse> reactivateMember(@PathVariable Long id ){
        return ResponseEntity.ok(memberService.reactivateMember(id));
    }
    @GetMapping("/me")
    public ResponseEntity<MemberResponse> getMyProfile(
        @AuthenticationPrincipal User currentUser) {

    return ResponseEntity.ok(memberService.getMyProfile(currentUser));
}

    
}
