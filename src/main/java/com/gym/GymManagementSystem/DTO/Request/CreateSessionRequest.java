package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateSessionRequest {
    @NotNull(message = "Member id is required!")
    @Positive(message = "Member id must be a positive number!")
    private Long memberId;

    @NotNull(message = "Trainer id is required!")
    @Positive(message = "Trainer id must be a positive number!")
    private Long trainerId;

    // ISO local date-time, e.g. 2026-12-14T10:00
    @NotBlank(message = "Start time is required!")
    private String startTime;

    @NotBlank(message = "End time is required!")
    private String endTime;
}