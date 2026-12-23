package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTrainingRecordRequest {
    @NotBlank(message = "Summary is required!")
    private String summary;
    
    private String progressNotes;
}
