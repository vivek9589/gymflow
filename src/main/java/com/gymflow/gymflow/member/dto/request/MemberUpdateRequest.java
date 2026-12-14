package com.gymflow.gymflow.member.dto.request;


import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.member.enums.MemberStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class MemberUpdateRequest {
    @NotBlank(message = "Name cannot be empty")
    private String name;

    @NotBlank(message = "Phone number is required")
    private String phone;



    private String email;
    private Double weight;
    private Double height;
    private String permanentAddress;
    private String occupation;
    private String medicalConditions;
    private MemberStatus memberStatus; // Allow owner to change status manually (e.g., ACTIVE/EXPIRED)
    private Gender gender;
    private String notes;
    private String profilePictureUrl;
}