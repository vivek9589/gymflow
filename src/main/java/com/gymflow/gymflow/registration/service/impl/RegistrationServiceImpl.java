package com.gymflow.gymflow.registration.service.impl;

import com.gymflow.gymflow.common.exception.BadRequestException;
import com.gymflow.gymflow.common.exception.ResourceNotFoundException;
import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.gym.repository.GymRepository;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.member.service.MemberService;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.plan.repository.PlanRepository;
import com.gymflow.gymflow.registration.dto.request.RegistrationApprovalRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationRejectRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationSubmissionRequest;
import com.gymflow.gymflow.registration.dto.response.RegistrationDetailsResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationListResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationPageResponse;
import com.gymflow.gymflow.registration.dto.response.RegistrationResponse;
import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;

import com.gymflow.gymflow.registration.mapper.RegistrationMapper;
import com.gymflow.gymflow.registration.repository.RegistrationRepository;
import com.gymflow.gymflow.registration.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RegistrationServiceImpl implements RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final GymRepository gymRepository;
    private final PlanRepository planRepository;
    private final RegistrationMapper registrationMapper;
    private final MemberService memberService;

    // upload service
    // private final CloudinaryService cloudinaryService;

    @Override
    public RegistrationResponse submitRegistration(
            RegistrationSubmissionRequest request,
            MultipartFile file
    ) {

        if (registrationRepository.existsByPhoneAndGymIdAndRegistrationStatusInAndDeletedFalse(
                request.getPhone(),
                request.getGymId(),
                RegistrationStatus.activeStatuses()
        )) {
            throw new BadRequestException(
                    "Registration request already exists for this phone number."
            );
        }

        Gym gym = gymRepository.findById(request.getGymId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Gym not found"));

        Plan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Plan not found"));

        String imageUrl = null;

        /*
        if (file != null && !file.isEmpty()) {
            imageUrl = cloudinaryService.upload(file);
        }
        */

        RegistrationRequest registration =
                registrationMapper.toEntity(
                        request,
                        gym,
                        plan,
                        imageUrl
                );

        registrationRepository.save(registration);

        return RegistrationResponse.builder()
                .id(registration.getId())
                .name(registration.getName())
                .phone(registration.getPhone())
                .status(registration.getRegistrationStatus())
                .submittedAt(registration.getCreatedAt())
                .message("Registration submitted successfully.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationPageResponse getRegistrations(
            Long gymId,
            int page,
            int size,
            RegistrationStatus status,
            PaymentStatus paymentStatus,
            String search
    ) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<RegistrationRequest> registrationPage =
                registrationRepository.findByGymIdAndDeletedFalse(
                        gymId,
                        pageable
                );

        List<RegistrationListResponse> registrations =
                registrationPage.getContent()
                        .stream()
                        .map(registration ->

                                RegistrationListResponse.builder()

                                        .id(registration.getId())

                                        .name(registration.getName())

                                        .phone(registration.getPhone())

                                        .planName(
                                                registration.getPlan().getName()
                                        )

                                        .amount(
                                                registration.getPaidAmount()
                                        )

                                        .paymentStatus(
                                                registration.getPaymentStatus()
                                        )

                                        .registrationStatus(
                                                registration.getRegistrationStatus()
                                        )

                                        .submittedAt(
                                                registration.getCreatedAt()
                                        )

                                        .build()

                        )
                        .toList();

        return RegistrationPageResponse.builder()

                .registrations(registrations)

                .totalElements(
                        registrationPage.getTotalElements()
                )

                .totalPages(
                        registrationPage.getTotalPages()
                )

                .currentPage(
                        registrationPage.getNumber()
                )

                .first(
                        registrationPage.isFirst()
                )

                .last(
                        registrationPage.isLast()
                )

                .build();
    }


    @Override
    @Transactional(readOnly = true)
    public RegistrationDetailsResponse getRegistration(Long id) {

        RegistrationRequest registration =
                registrationRepository
                        .findByIdAndDeletedFalse(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Registration not found"
                                )
                        );

        return RegistrationDetailsResponse.builder()

                .id(registration.getId())

                .name(registration.getName())

                .phone(registration.getPhone())

                .email(registration.getEmail())

                .gender(registration.getGender())

                .dob(registration.getDob())

                .height(registration.getHeight())

                .weight(registration.getWeight())

                .bloodGroup(registration.getBloodGroup())

                .occupation(registration.getOccupation())

                .fatherName(registration.getFatherName())

                .permanentAddress(
                        registration.getPermanentAddress()
                )

                .medicalConditions(
                        registration.getMedicalConditions()
                )

                .remarks(
                        registration.getNotes()
                )

                .profilePictureUrl(
                        registration.getProfilePictureUrl()
                )

                .planName(
                        registration.getPlan().getName()
                )

                .amount(
                        registration.getPaidAmount()
                )

                .paymentMode(
                        registration.getPaymentMode()
                )

                .paymentStatus(
                        registration.getPaymentStatus()
                )

                .registrationStatus(
                        registration.getRegistrationStatus()
                )

                .approvedAt(
                        registration.getApprovedAt()
                )

                .rejectionReason(
                        registration.getRejectionReason()
                )

                .submittedAt(
                        registration.getCreatedAt()
                )

                .build();
    }

    @Override
    public void approveRegistration(
            Long registrationId,
            RegistrationApprovalRequest request
    ) {

        RegistrationRequest registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Registration not found"
                                ));

        if (registration.getRegistrationStatus() != RegistrationStatus.PENDING) {
            throw new BadRequestException(
                    "Registration already processed."
            );
        }

        MemberJoinRequest memberRequest =
                registrationMapper.toMemberJoinRequest(
                        registration,
                        request
                );

        memberService.registerMember(
                memberRequest,
                null
        );

        registration.setRegistrationStatus(
                RegistrationStatus.APPROVED
        );

        registration.setApprovedAt(
                LocalDateTime.now()
        );

        registrationRepository.save(
                registration
        );
    }

    @Override
    public void rejectRegistration(
            Long registrationId,
            RegistrationRejectRequest request
    ) {

        RegistrationRequest registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Registration not found"
                                ));

        if (registration.getRegistrationStatus() != RegistrationStatus.PENDING) {
            throw new BadRequestException(
                    "Registration already processed."
            );
        }

        registration.setRegistrationStatus(
                RegistrationStatus.REJECTED
        );

        registration.setRejectedAt(
                LocalDateTime.now()
        );

        registration.setRejectionReason(
                request.getReason()
        );

        registrationRepository.save(
                registration
        );
    }

}