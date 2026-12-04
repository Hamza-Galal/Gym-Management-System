package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateSpecializationRequest {
    @NotBlank(message = "Specialization name is required!")
    @Size(max = 100 , message = "Specialization name must not exceed 100 characters!")
    private String name;

    @NotBlank(message = "description is required!")
    @Size(max = 150 , message = "description must not exceed 100 characters!")
    private String description;

}
