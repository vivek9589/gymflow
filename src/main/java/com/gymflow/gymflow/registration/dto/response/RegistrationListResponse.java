package com.gymflow.gymflow.registration.dto.response;


import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RegistrationListResponse {

    private Long id;

    private String name;

    private String phone;

    private String planName;

    private BigDecimal amount;

    private PaymentStatus paymentStatus;

    private RegistrationStatus registrationStatus;

    private LocalDateTime submittedAt;

}
