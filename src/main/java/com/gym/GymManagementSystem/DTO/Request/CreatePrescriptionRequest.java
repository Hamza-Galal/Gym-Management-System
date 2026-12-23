package com.gym.GymManagementSystem.DTO.Request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class CreatePrescriptionRequest {
    @NotEmpty(message = "At least one prescription is required!")
    private List<@NotNull(message = "Prescription must not be null") @Valid ExerciseItemRequest> prescriptions;
}
