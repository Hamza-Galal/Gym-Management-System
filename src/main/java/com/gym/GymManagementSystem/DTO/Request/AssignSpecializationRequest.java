package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssignSpecializationRequest {
    @NotNull(message = "Specialization id is required!")
    @Positive(message = "Specialization id  must be positive!")
    private Long specializationId;
}
