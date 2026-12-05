package com.gym.GymManagementSystem.DTO.Response;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class AvailabilityResponse {
    private Long id;
    private Long trainerId;
    private String dayOfWeek;
    private String startTime;
    private String endTime;
    private LocalDateTime createdAt;
}
