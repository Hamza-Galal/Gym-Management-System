package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExerciseItemRequest {
    @NotBlank(message = "Exercise name is required!")
    @Size(max = 100, message = "Exercise name must not exceed 100 characters")
    private String exerciseName;

    @NotNull(message = "Sets is required!")
    @Min(value = 1, message = "Sets must be at least 1")
    private Integer sets;

    @NotNull(message = "Repetitions is required!")
    @Min(value = 1, message = "Repetitions must be at least 1")
    private Integer repetitions;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}
