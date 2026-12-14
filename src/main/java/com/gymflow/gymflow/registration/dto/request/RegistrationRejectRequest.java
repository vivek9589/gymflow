package com.gymflow.gymflow.registration.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegistrationRejectRequest {

    @NotBlank(message = "Please provide rejection reason")
    private String reason;

}