package com.gymflow.gymflow.registration.controller;

import com.gymflow.gymflow.common.dto.ApiResponse;
import com.gymflow.gymflow.registration.dto.request.RegistrationApprovalRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationRejectRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationSubmissionRequest;
import com.gymflow.gymflow.registration.dto.response.RegistrationDetailsResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationPageResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationResponse;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import com.gymflow.gymflow.registration.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
@Slf4j
public class RegistrationController {

    private final RegistrationService registrationService;

    /**
     * Public endpoint
     * Used by QR Self Registration
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<RegistrationResponse>> submitRegistration(

            @RequestPart("registrationData")
            @Valid
            RegistrationSubmissionRequest request,

            @RequestPart(value = "file", required = false)
            MultipartFile file
    ) {

        log.info(
                "New self registration request. Gym={}, Phone={}",
                request.getGymId(),
                request.getPhone()
        );

        RegistrationResponse response =
                registrationService.submitRegistration(request, file);

        return ResponseEntity.ok(
                ApiResponse.success(
                        response,
                        "Registration request submitted successfully."
                )
        );

    }

    /**
     * Owner Dashboard
     * Pending Requests List
     */
    @GetMapping("/gym/{gymId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<RegistrationPageResponse>> getRegistrations(

            @PathVariable
            Long gymId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(required = false)
            RegistrationStatus status,

            @RequestParam(required = false)
            PaymentStatus paymentStatus,

            @RequestParam(required = false)
            String search

    ) {

        return ResponseEntity.ok(

                ApiResponse.success(

                        registrationService.getRegistrations(
                                gymId,
                                page,
                                size,
                                status,
                                paymentStatus,
                                search
                        )

                )

        );

    }

    /**
     * Owner Dashboard
     * View Registration Details
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<RegistrationDetailsResponse>> getRegistration(

            @PathVariable
            Long id

    ) {

        return ResponseEntity.ok(

                ApiResponse.success(

                        registrationService.getRegistration(id)

                )

        );

    }

    /**
     * Owner Dashboard
     * Approve Registration
     */
    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<Void>> approveRegistration(

            @PathVariable
            Long id,

            @RequestBody(required = false)
            RegistrationApprovalRequest request

    ) {

        registrationService.approveRegistration(
                id,
                request
        );

        return ResponseEntity.ok(

                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Registration approved successfully.")
                        .build()

        );

    }

    /**
     * Owner Dashboard
     * Reject Registration
     */
    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<Void>> rejectRegistration(

            @PathVariable
            Long id,

            @Valid
            @RequestBody
            RegistrationRejectRequest request

    ) {

        registrationService.rejectRegistration(
                id,
                request
        );

        return ResponseEntity.ok(

                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Registration rejected successfully.")
                        .build()

        );

    }

}