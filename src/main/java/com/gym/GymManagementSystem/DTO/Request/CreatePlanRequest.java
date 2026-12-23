package com.gym.GymManagementSystem.DTO.Request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePlanRequest {
@NotBlank(message = "Name is required!")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Price is required!")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 8, fraction = 2, message = "Price can have at most 2 decimals")
    private BigDecimal price;

    @NotNull(message = "Duration is required!")
    @Min(value = 1, message = "Duration must be at least 1 day")
    @Max(value = 3650, message = "Duration must not exceed 3650 days")
    private Integer durationDays;
}
