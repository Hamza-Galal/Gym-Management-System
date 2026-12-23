package com.gym.GymManagementSystem.DTO.Response;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class TrainingRecordResponse {
    private Long id;
    private Long sessionId;
    private Long memberId;
    private Long trainerId;
    private String summary;
    private String progressNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
