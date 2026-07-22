package com.gymflow.gymflow.registration.service.impl;

import com.gymflow.gymflow.common.exception.*;
import com.gymflow.gymflow.common.service.CloudinaryService;
import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.gym.repository.GymRepository;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.member.dto.response.MemberResponse;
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
import com.gymflow.gymflow.registration.specification.RegistrationSpecification;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;



@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RegistrationServiceImpl implements RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final GymRepository gymRepository;
    private final PlanRepository planRepository;
    private final CloudinaryService cloudinaryService;
    private final MemberService memberService;
    private final RegistrationMapper registrationMapper;

    @Override
    @Transactional
    public RegistrationResponse submitRegistration(
            RegistrationSubmissionRequest request,
            MultipartFile file) {

        log.info("Processing registration request for phone={} gym={}",
                request.getPhone(),
                request.getGymId());

        Gym gym = validateGym(request.getGymId());
        Plan plan = validatePlan(request.getPlanId(), gym);
        validateDuplicateRequest(request.getPhone(), gym.getId());

        String imageUrl = uploadProfilePicture(file);

        RegistrationRequest registration = buildRegistrationRequest(
                request,
                gym,
                plan,
                imageUrl
        );

        RegistrationRequest saved = registrationRepository.save(registration);

        log.info("Registration request {} created successfully.", saved.getId());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public RegistrationPageResponse getRegistrations(
            Long gymId,
            int page,
            int size,
            RegistrationStatus status,
            PaymentStatus paymentStatus,
            String search
    ) {

        log.info("Fetching registrations for gym={}", gymId);

        Pageable pageable = buildPageable(page, size);

        Specification<RegistrationRequest> specification =
                buildSpecification(
                        gymId,
                        status,
                        paymentStatus,
                        search
                );

        Page<RegistrationRequest> registrationPage =
                registrationRepository.findAll(
                        specification,
                        pageable
                );

        return buildPageResponse(registrationPage);

    }
    private Pageable buildPageable(
            int page,
            int size
    ) {

        return PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

    }

    private Specification<RegistrationRequest> buildSpecification(
            Long gymId,
            RegistrationStatus status,
            PaymentStatus paymentStatus,
            String search
    ) {

        return Specification
                .where(RegistrationSpecification.belongsToGym(gymId))
                .and(RegistrationSpecification.hasStatus(status))
                .and(RegistrationSpecification.hasPaymentStatus(paymentStatus))
                .and(RegistrationSpecification.search(search));

    }

    private RegistrationPageResponse buildPageResponse(
            Page<RegistrationRequest> registrationPage
    ) {

        return RegistrationPageResponse.builder()
                .registrations(
                        registrationPage
                                .getContent()
                                .stream()
                                .map(this::mapToListResponse)
                                .toList()
                )
                .totalElements(registrationPage.getTotalElements())
                .totalPages(registrationPage.getTotalPages())
                .currentPage(registrationPage.getNumber())
                .first(registrationPage.isFirst())
                .last(registrationPage.isLast())
                .build();

    }

    @Override
    @Transactional
    public RegistrationDetailsResponse getRegistration(Long id) {

        log.info("Fetching registration details. id={}", id);

        RegistrationRequest registration =
                validateRegistration(id);

        return mapToDetailsResponse(registration);

    }

    @Override
    @Transactional
    public void approveRegistration(Long registrationId, RegistrationApprovalRequest request) {
        RegistrationRequest registration = validateRegistration(registrationId);
        validatePending(registration);

        MemberJoinRequest memberRequest =
                registrationMapper.toMemberJoinRequest(registration);

        MemberResponse createdMember =
                memberService.registerMember(memberRequest);

        markApproved(registration);

        log.info("Registration {} approved successfully.", registrationId);
    }

    @Override
    @Transactional
    public void rejectRegistration(Long registrationId, RegistrationRejectRequest request) {
        RegistrationRequest registration = validateRegistration(registrationId);
        validatePending(registration);

        registration.setRegistrationStatus(RegistrationStatus.REJECTED);
        registration.setRemarks(request.getReason());
        registrationRepository.save(registration);

        log.info("Registration {} rejected with reason: {}", registrationId, request.getReason());
    }

    // ----------------- Helpers -----------------

    private Gym validateGym(Long gymId) {
        return gymRepository.findById(gymId)
                .orElseThrow(() -> new GymNotFoundException("Invalid Gym Id : " + gymId));
    }

    private Plan validatePlan(Long planId, Gym gym) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Selected plan not found."));

        if (!plan.getGym().getId().equals(gym.getId())) {
            throw new PlanOwnershipException("Selected plan doesn't belong to this gym.");
        }
        return plan;
    }

    private void validateDuplicateRequest(String phone, Long gymId) {
        boolean exists = registrationRepository
                .existsByPhoneAndGymIdAndRegistrationStatusAndDeletedFalse(
                        phone,
                        gymId,
                        RegistrationStatus.PENDING
                );

        if (exists) {
            log.warn("Duplicate registration detected. Phone={}", phone);
            throw new DuplicateRegistrationException("A registration request is already pending.");
        }
    }

    private String uploadProfilePicture(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        log.info("Uploading registration profile picture.");
        try{

            return cloudinaryService.uploadImage(file);

        }
        catch(Exception ex){

            log.error(
                    "Profile upload failed",
                    ex
            );

            throw new ImageUploadException(
                    "Unable to upload profile picture."
            );

        }
    }

    private RegistrationResponse mapToResponse(RegistrationRequest registration) {
        return RegistrationResponse.builder()
                .id(registration.getId())
                .name(registration.getName())
                .phone(registration.getPhone())
                .status(registration.getRegistrationStatus())
                .submittedAt(registration.getCreatedAt())
                .message("Registration request submitted successfully.")
                .build();
    }

    private RegistrationRequest buildRegistrationRequest(
            RegistrationSubmissionRequest request,
            Gym gym,
            Plan plan,
            String imageUrl
    ) {
        return RegistrationRequest.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .gender(request.getGender())
                .dob(request.getDob())
                .bloodGroup(request.getBloodGroup())
                .height(request.getHeight())
                .weight(request.getWeight())
                .occupation(request.getOccupation())
                .fatherName(request.getFatherName())
                .permanentAddress(request.getPermanentAddress())
                .medicalConditions(request.getMedicalConditions())
                .remarks(request.getRemarks())
                .gym(gym)
                .plan(plan)
                .profilePictureUrl(imageUrl)
                .paymentMode(request.getPaymentMode())
                .amount(plan.getPrice())
                .paymentStatus(PaymentStatus.NOT_PAID)
                .registrationStatus(RegistrationStatus.PENDING)
                .build();
    }

    private RegistrationRequest validateRegistration(Long id) {
        return registrationRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new RegistrationNotFoundException("Registration request not found."));
    }

    private void validatePending(RegistrationRequest request) {
        if (request.getRegistrationStatus() != RegistrationStatus.PENDING) {
            throw new InvalidRegistrationStateException("Only pending registrations can be approved or rejected.");
        }
    }

    private void markApproved(RegistrationRequest request) {
        request.setRegistrationStatus(RegistrationStatus.APPROVED);
        registrationRepository.save(request);
    }

    private RegistrationListResponse mapToListResponse(
            RegistrationRequest registration
    ) {

        return RegistrationListResponse.builder()
                .id(registration.getId())
                .name(registration.getName())
                .phone(registration.getPhone())
                .planName(registration.getPlan().getName())
                .amount(registration.getAmount())
                .paymentStatus(registration.getPaymentStatus())
                .registrationStatus(registration.getRegistrationStatus())
                .submittedAt(registration.getCreatedAt())
                .build();

    }

    private RegistrationDetailsResponse mapToDetailsResponse(
            RegistrationRequest registration
    ) {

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
                .permanentAddress(registration.getPermanentAddress())
                .medicalConditions(registration.getMedicalConditions())
                .remarks(registration.getRemarks())
                .profilePictureUrl(registration.getProfilePictureUrl())

                .planName(registration.getPlan().getName())

                .amount(registration.getAmount())
                .paymentMode(registration.getPaymentMode())
                .paymentStatus(registration.getPaymentStatus())

                .registrationStatus(registration.getRegistrationStatus())

                .approvedAt(registration.getApprovedAt())

                .rejectionReason(registration.getRejectionReason())

                .submittedAt(registration.getCreatedAt())

                .build();

    }
}



