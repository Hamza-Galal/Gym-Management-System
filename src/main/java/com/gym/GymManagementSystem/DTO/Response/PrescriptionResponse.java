package com.gym.GymManagementSystem.DTO.Response;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class PrescriptionResponse {
    private Long id;
    private Long trainingRecordId;
    private String exerciseName;
    private int sets;
    private int repetitions;
    private String notes;
    private LocalDateTime createdAt;
}
