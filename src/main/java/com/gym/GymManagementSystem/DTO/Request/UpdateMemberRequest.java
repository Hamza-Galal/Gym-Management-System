package com.gym.GymManagementSystem.DTO.Request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UpdateMemberRequest {
   @NotBlank(message = "First name is required!")
   @Size(max = 100 , message = "name must not exceed 100 characters")
   private String firstName;

   @NotBlank(message = "Last name is required!")
   @Size(max = 100 , message = "name must not exceed 100 characters")
   private String lastName;

   @NotBlank(message = "Email is required!")
   @Email(message = "Invalid Email format!")
   @Size(max = 150 , message = "Email must not exceed 150 characters!")
   private String email;

   @NotBlank(message = "Phone Number is required!")
    @Pattern(
        regexp = "^(\\+20|0020|0)1[0125][0-9]{8}$",
        message = "Phone Number must be a vaild Egyptian Number!"
    )
    private String phoneNumber;
}
