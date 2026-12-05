package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateAvailabilityRequest {
    @NotBlank(message = "Day of week is required!")
    private String dayOfWeek;

    @NotBlank(message = "Start time is required!")
    private String startTime;

    @NotBlank(message = "End time is required!")
    private String endTime;
}
