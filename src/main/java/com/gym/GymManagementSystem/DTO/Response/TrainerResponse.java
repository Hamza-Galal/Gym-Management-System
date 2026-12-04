package com.gym.GymManagementSystem.DTO.Response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gym.GymManagementSystem.Model.Enums.Gender;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@JsonInclude(JsonInclude.Include.NON_NULL)
@NoArgsConstructor
@Getter
@Setter
public class TrainerResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private Gender gender;
    private BigDecimal sessionFee;
    private int experienceYears;
    private boolean active;

    private Long specializationId;
    private String specializationName;
    private String sepcializationDescription;

    private String certificationNumber;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private LocalDateTime createdAt;




}
