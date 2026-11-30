package com.gym.GymManagementSystem.DTO.Request;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.gym.GymManagementSystem.Model.Enums.Gender;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTrainerRequest {
    @NotBlank(message = "First Name is required!")
    @Size(max = 100 , message = "name must not exceed 100 characters")
    private  String firstName;

    @NotBlank(message = "Last Name is required!")
    @Size(max = 100 , message = "name must not exceed 100 characters")
    private  String lastName;

    @NotBlank(message = "Email is required!")
    @Email(message = "Invalid Email Format!")
    @Size(max = 150 , message = "email must not exceed 150 characters")
    private String email;

    @NotBlank(message = "Password is required!")
    @Size(min = 8 , max = 72 ,message = "Password must be in between 8 to 72 characters")
    private String password;

    @NotBlank(message = "Phone Number is required!")
    @Pattern(
        regexp = "^(\\+20|0020|0)1[0125][0-9]{8}$",
        message = "Phone Number must be a vaild Egyptian Number!"
    )
    private String phoneNumber;

    @NotNull(message = "Gender is required!")
    private Gender gender;

    @NotNull(message = "Date Of Birth is required!")
    @Past(message = "Date Of Birth Must be in the past!")
    private LocalDate dateOfBirth;

    @NotBlank(message = "Certification number is required!")
    @Size(max = 50 , message = "Certification number must not exceed 50 characters!")
    private String certificationNumber;

    @NotNull(message = "Session fee is required!")
    @DecimalMin(value = "0.00", inclusive = false , message = "Session fee must be greater than 0!")
    @DecimalMax(value = "3500.00", message = "Session fee must not exceed 3500.00!")
    @Digits(integer = 8 , fraction = 2 , message = "Session fee must have at most 2 decimal places!")
    private BigDecimal sessionFee;

    @NotNull(message = "Experience years is required!")
    @Min(value = 0 , message = "Experience years cannot be 0 or negative!")
    @Max(value = 35 , message = "Experience is unrealistic (Maximum: 35 years)")
    private Integer experienceYears;

    
}
