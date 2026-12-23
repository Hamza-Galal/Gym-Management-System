package com.gym.GymManagementSystem.DTO.Response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class SessionResponse {
    private Long id;
    private Long memberId;
    private String memberName;
    private Long trainerId;
    private String trainerName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal fee;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}