package com.gymflow.gymflow.registration.service;

import com.gymflow.gymflow.registration.dto.request.RegistrationApprovalRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationRejectRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationSubmissionRequest;
import com.gymflow.gymflow.registration.dto.response.RegistrationDetailsResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationPageResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationResponse;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import org.springframework.web.multipart.MultipartFile;

public interface RegistrationService {

    RegistrationResponse submitRegistration(
            RegistrationSubmissionRequest request,
            MultipartFile file
    );

    RegistrationPageResponse getRegistrations(
            Long gymId,
            int page,
            int size,
            RegistrationStatus status,
            PaymentStatus paymentStatus,
            String search
    );

    RegistrationDetailsResponse getRegistration(Long id);

    void approveRegistration(
            Long registrationId,
            RegistrationApprovalRequest request
    );

    void rejectRegistration(
            Long registrationId,
            RegistrationRejectRequest request
    );

}