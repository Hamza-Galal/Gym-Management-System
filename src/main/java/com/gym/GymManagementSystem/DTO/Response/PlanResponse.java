package com.gym.GymManagementSystem.DTO.Response;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PlanResponse {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private int durationDays;
    private boolean active;
}
