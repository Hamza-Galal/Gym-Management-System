package com.gym.GymManagementSystem.DTO.Response;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class SpecializationResponse {
    private Long id;
    private String name;
    private String description;
    private LocalDateTime createdAt;
}
