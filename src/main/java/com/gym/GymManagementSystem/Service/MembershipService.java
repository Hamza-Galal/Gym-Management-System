package com.gym.GymManagementSystem.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.PurchaseMemberShipRequest;
import com.gym.GymManagementSystem.DTO.Response.MembershipResponse;
import com.gym.GymManagementSystem.Exception.BusinessRuleException;
import com.gym.GymManagementSystem.Exception.MembershipOverlapException;
import com.gym.GymManagementSystem.Exception.ResourceAccessDeniedException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Exception.ValidationException;
import com.gym.GymManagementSystem.Model.Member;
import com.gym.GymManagementSystem.Model.Membership;
import com.gym.GymManagementSystem.Model.MembershipPlan;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.MembershipStatus;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.MemberRepository;
import com.gym.GymManagementSystem.Repository.MembershipPlanRepository;
import com.gym.GymManagementSystem.Repository.MembershipRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class MembershipService {
    private final MembershipRepository membershipRepository;
    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    @Transactional
    public MembershipResponse purchase(Long memberId, PurchaseMemberShipRequest request, User user) {
        Member member = memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member Not Found with id: " + memberId));
        checkAccess(member, user);

        MembershipPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Plan Not Found with id: " + request.getPlanId()));
        if (!plan.isActive()) {
            throw new BusinessRuleException("This plan is archived and cannot be purchased");
        }
        if (!member.isActive()) {
            throw new BusinessRuleException("Member is not active");
        }

        LocalDate today = LocalDate.now(clock);
        LocalDate start = request.getStartDate() != null ? request.getStartDate() : today;
        if (start.isBefore(today)) {
            throw new ValidationException("Start date cannot be in the past");
        }
        LocalDate end = start.plusDays(plan.getDurationDays() - 1L);

        if (membershipRepository.existsOverlapping(memberId, start, end)) {
            throw new MembershipOverlapException(
                    "Member already has a membership covering these dates");
        }

        Membership membership = new Membership();
        membership.setMember(member);
        membership.setPlan(plan);
        membership.setStartDate(start);
        membership.setEndDate(end);
        membership.setPricePaid(plan.getPrice());
        membership.setPurchasedAt(LocalDateTime.now(clock));
        return toResponse(membershipRepository.save(membership));
    }

    @Transactional(readOnly = true)
    public List<MembershipResponse> getByMember(Long memberId, User user) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member Not Found with id: " + memberId));
        checkAccess(member, user);
        return membershipRepository.findByMemberIdOrderByStartDateDesc(memberId).stream()
                .map(this::toResponse)
                .toList();
    }

    private void checkAccess(Member member, User user) {
        if (user.getRole() != Role.ADMIN && !member.getUser().getId().equals(user.getId())) {
            throw new ResourceAccessDeniedException("You can only access your own memberships");
        }
    }

    private MembershipResponse toResponse(Membership m) {
        LocalDate today = LocalDate.now(clock);
        MembershipStatus status = m.getEndDate().isBefore(today) ? MembershipStatus.EXPIRED
                : m.getStartDate().isAfter(today) ? MembershipStatus.UPCOMING
                : MembershipStatus.ACTIVE;

        MembershipResponse response = new MembershipResponse();
        response.setId(m.getId());
        response.setMemberId(m.getMember().getId());
        response.setPlanId(m.getPlan().getId());
        response.setPlanName(m.getPlan().getName());
        response.setStartDate(m.getStartDate());
        response.setEndDate(m.getEndDate());
        response.setPricePaid(m.getPricePaid());
        response.setStatus(status.name());
        response.setPurchasedAt(m.getPurchasedAt());
        return response;
    }
}
