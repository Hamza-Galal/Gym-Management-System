package com.gym.GymManagementSystem.Service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gym.GymManagementSystem.DTO.Request.CreatePlanRequest;
import com.gym.GymManagementSystem.DTO.Response.PlanResponse;
import com.gym.GymManagementSystem.Exception.DuplicateResourceException;
import com.gym.GymManagementSystem.Exception.ResourceNotFoundException;
import com.gym.GymManagementSystem.Model.MembershipPlan;
import com.gym.GymManagementSystem.Model.User;
import com.gym.GymManagementSystem.Model.Enums.Role;
import com.gym.GymManagementSystem.Repository.MembershipPlanRepository;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class MembershipPlanService {
    private final MembershipPlanRepository planRepository;

    @Transactional
    public PlanResponse create(CreatePlanRequest request) {
        String name = request.getName().trim();
        if (planRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Plan name already exists");
        }
        MembershipPlan plan = new MembershipPlan();
        plan.setName(name);
        plan.setDescription(request.getDescription());
        plan.setPrice(request.getPrice());
        plan.setDurationDays(request.getDurationDays());
        return toResponse(planRepository.save(plan));
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getAll(User user) {
        List<MembershipPlan> plans = user.getRole() == Role.ADMIN
                ? planRepository.findAll()
                : planRepository.findByActiveTrue();
        return plans.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PlanResponse getById(Long id) {
        return toResponse(findPlan(id));
    }

    @Transactional
    public PlanResponse archive(Long id) {
        MembershipPlan plan = findPlan(id);
        plan.setActive(false);
        return toResponse(plan);
    }

    private MembershipPlan findPlan(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan Not Found with id: " + id));
    }

    private PlanResponse toResponse(MembershipPlan plan) {
        PlanResponse response = new PlanResponse();
        response.setId(plan.getId());
        response.setName(plan.getName());
        response.setDescription(plan.getDescription());
        response.setPrice(plan.getPrice());
        response.setDurationDays(plan.getDurationDays());
        response.setActive(plan.isActive());
        return response;
    }
}
