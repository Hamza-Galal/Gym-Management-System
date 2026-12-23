package com.gym.GymManagementSystem.DTO.Request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurchaseMemberShipRequest {
    @NotNull(message = "Plan id is required!")
    @Positive(message = "Plan id must be positive")
    private Long planId;

    private LocalDate startDate; 
}
