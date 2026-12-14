package com.gymflow.gymflow.registration.dto.response;

import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class RegistrationResponse {

    private Long id;

    private String name;

    private String phone;

    private RegistrationStatus status;

    private LocalDateTime submittedAt;

    private String message;

}