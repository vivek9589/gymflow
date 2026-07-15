package com.gymflow.gymflow.member.service.impl;

import com.gymflow.gymflow.common.exception.MemberNotFoundException;
import com.gymflow.gymflow.common.exception.PlanNotFoundException;
import com.gymflow.gymflow.common.exception.GymNotFoundException;
import com.gymflow.gymflow.common.exception.NotificationTemplateNotFoundException;
import com.gymflow.gymflow.common.service.CloudinaryService;
import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.gym.repository.GymRepository;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.member.dto.request.MemberUpdateRequest;
import com.gymflow.gymflow.member.dto.response.*;
import com.gymflow.gymflow.member.entity.Member;
import com.gymflow.gymflow.member.repository.MemberRepository;
import com.gymflow.gymflow.member.service.MemberService;
import com.gymflow.gymflow.member.specification.MemberSpecification;
import com.gymflow.gymflow.notification.entity.NotificationTemplate;
import com.gymflow.gymflow.notification.repository.NotificationTemplateRepository;
import com.gymflow.gymflow.notification.service.NotificationService;
import com.gymflow.gymflow.payment.entity.Subscription;
import com.gymflow.gymflow.payment.service.PaymentService;
import com.gymflow.gymflow.payment.service.SubscriptionService;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.plan.repository.PlanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Implementation of MemberService with business logic
 * for registration, subscription renewal, updates, and search.
 */

@Service
@RequiredArgsConstructor
@Slf4j
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final GymRepository gymRepository;
    private final PlanRepository planRepository;
    private final NotificationService notificationService;
    private final NotificationTemplateRepository notificationTemplateRepository;
    private final SubscriptionService subscriptionService;
    private final PaymentService paymentService;
    private final CloudinaryService cloudinaryService;

    @Override
    @Transactional
    public MemberResponse registerMember(MemberJoinRequest request, MultipartFile file) {
        log.info("Processing multi-tenant registration for gym Id: {}", request.getGymId());

        // 1. Strict SaaS Boundary Isolation
        Gym gym = gymRepository.findById(request.getGymId())
                .orElseThrow(() -> new GymNotFoundException("Invalid Gym ID: " + request.getGymId()));

        Plan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new PlanNotFoundException("Selected pricing plan not found"));

        if (!plan.getGym().getId().equals(gym.getId())) {
            throw new IllegalArgumentException("Cross-tenant violation: Selected plan does not belong to this gym.");
        }

        // 2. Resolve Payment Criteria
        boolean isPaid = request.isPaid() ||
                (request.getInitialPayment() != null && request.getInitialPayment().compareTo(BigDecimal.ZERO) > 0);

        LocalDate alignmentStartDate = (request.getStartDate() != null) ? request.getStartDate() : LocalDate.now();

        // 3. Persist core Identity Pass (Attendance Token mapping)
        Member member = Member.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .email(request.getEmail())
                .bloodGroup(request.getBloodGroup())
                .weight(request.getWeight())
                .height(request.getHeight())
                .dob(request.getDob())
                .occupation(request.getOccupation())
                .fatherName(request.getFatherName())
                .permanentAddress(request.getPermanentAddress())
                .medicalConditions(request.getMedicalConditions())
                .gender(request.getGender())
                .notes(request.getNotes())
                .initialPayment(request.getInitialPayment() != null ? request.getInitialPayment() : BigDecimal.ZERO)
                .gym(gym)
                .registrationDate(LocalDate.now())
                .status(isPaid ? "ACTIVE" : "PENDING") // Attendance-gated starting status
                .checkInToken(java.util.UUID.randomUUID().toString()) // Unique hardware access key
                .build();

        // Save initially to guarantee a database ID exists before file upload linkage
        Member savedMember = memberRepository.save(member);

        // 🔥 NEW: Handle profile picture implicitly if present
        if (file != null && !file.isEmpty()) {
            log.info("Implicitly uploading profile picture to Cloudinary for new member ID: {}", savedMember.getId());
            try {
                // Process file binary to Cloudinary using your existing service
                String uploadedUrl = cloudinaryService.uploadImage(file);
                savedMember.setProfilePictureUrl(uploadedUrl);

                // Re-save or let Hibernate's transactional dirty check flush changes automatically.
                // We save explicitly to ensure the mapped entity response contains the URL instantly.
                savedMember = memberRepository.save(savedMember);
            } catch (Exception e) {
                log.error("Failed to upload profile picture for registered member ID: {}", savedMember.getId(), e);
                // Decide if picture upload failure should fail the whole transaction.
                // Throwing an exception here rolls back the DB entry. If you want registration
                // to succeed regardless, wrap the try-catch without rethrowing.
                throw new RuntimeException("Profile picture upload failed. Registration aborted.", e);
            }
        }

        // 4. Bind the Subscription Contract Lifecycle
        Subscription subscription = subscriptionService.createSubscription(
                savedMember.getId(), plan.getId(), gym.getId(), isPaid, alignmentStartDate
        );

        // 5. Fire Independent Transaction Ledger
        if (isPaid) {
            BigDecimal paymentAmount = (request.getInitialPayment() != null && request.getInitialPayment().compareTo(BigDecimal.ZERO) > 0)
                    ? request.getInitialPayment()
                    : plan.getPrice();

            paymentService.addPayment(
                    savedMember.getId(), subscription.getId(), gym.getId(),
                    paymentAmount, request.getPaymentMode(), request.getTransactionRef()
            );
        }

        // 6. Synchronize snapshots onto Member for sub-millisecond Attendance Check-Ins
        savedMember.setCurrentPlan(plan);
        savedMember.setSubscriptionStartDate(subscription.getStartDate());
        savedMember.setExpiryDate(subscription.getEndDate());
        savedMember.setStatus(subscription.getStatus());

        // Capture tracking details for safe async closure execution
        final Long asyncMemberId = savedMember.getId();
        final String asyncStatus = savedMember.getStatus();

        // 7. Guarded Event Bus Notifications - Asynchronous, Non-Blocking Thread Execution
        if ("ACTIVE".equals(asyncStatus)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    // Introduce a tiny sleep buffer if needed, or let async threads fetch cleanly
                    Thread.sleep(300);

                    notificationTemplateRepository.findByName("MEMBER_WELCOME")
                            .ifPresent(template -> notificationService.sendNotification(asyncMemberId, template.getId()));

                    notificationTemplateRepository.findByName("MEMBER_PLAN_DETAILS")
                            .ifPresent(template -> notificationService.sendNotification(asyncMemberId, template.getId()));

                    notificationTemplateRepository.findByName("MEMBER_ACCESS_PASS")
                            .ifPresent(template -> notificationService.sendNotification(asyncMemberId, template.getId()));

                    log.info("Asynchronous multi-message sequence successfully processed for member: {}", asyncMemberId);
                } catch (Exception e) {
                    log.error("Guarded asynchronous notification chain failed for member: {}", asyncMemberId, e);
                }
            });
        }

        return mapToResponse(savedMember);
    }

    private MemberResponse convertToMemberResponse(Member member) {
        return MemberResponse.builder()
                .id(member.getId())
                .name(member.getName())
                .phone(member.getPhone())
                .email(member.getEmail())
                .bloodGroup(member.getBloodGroup())
                .weight(member.getWeight())
                .height(member.getHeight())
                .occupation(member.getOccupation())
                .permanentAddress(member.getPermanentAddress())
                .medicalConditions(member.getMedicalConditions())
                .status(member.getStatus())
                .expiryDate(member.getExpiryDate())
                .registrationDate(member.getRegistrationDate()) // Mapped missing field
                .initialPayment(member.getInitialPayment())   // Mapped missing field
                .planName(member.getCurrentPlan() != null ? member.getCurrentPlan().getName() : null) // Mapped missing field
                .checkInToken(member.getCheckInToken())
                .build();
    }


    @Override
    @Transactional
    public void renewSubscription(Long memberId, Long planId,
                                  BigDecimal amountPaid,
                                  String paymentMode,
                                  String transactionRef) {
        log.info("Processing SaaS subscription renewal for memberId={} planId={}", memberId, planId);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException("Member not found"));

        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new PlanNotFoundException("Selected renewal plan not found"));

        // Tenant Check Guard
        if (!plan.getGym().getId().equals(member.getGym().getId())) {
            throw new IllegalArgumentException("Cross-tenant violation: Plan does not match member gym footprint.");
        }

        // 1. Calculate base date window (Seamless uninterrupted renewal timeline)
        LocalDate baseStartDate = LocalDate.now();
        if (member.getExpiryDate() != null && member.getExpiryDate().isAfter(LocalDate.now())) {
            baseStartDate = member.getExpiryDate(); // Extends from current expiry seamlessly
        }

        boolean isPaid = (amountPaid != null && amountPaid.compareTo(BigDecimal.ZERO) > 0);

        // 2. Generate new Subscription Instance contract
        Subscription subscription = subscriptionService.createSubscription(
                memberId, planId, member.getGym().getId(), isPaid, baseStartDate
        );

        // 3. Log financial event into Ledger (This ensures your dashboard updates cleanly!)
        if (isPaid) {
            paymentService.addPayment(
                    memberId, subscription.getId(), member.getGym().getId(),
                    amountPaid, paymentMode, transactionRef
            );
        }

        // 4. Update access control points back onto Member record
        member.setCurrentPlan(plan);
        member.setSubscriptionStartDate(subscription.getStartDate());
        member.setExpiryDate(subscription.getEndDate());

        // ATTENDANCE ALIGNED: Maps purely to "ACTIVE" or subscription status ("PENDING" if unpaid).
        // This allows your attendance hardware/software checks to pass smoothly.
        member.setStatus(subscription.getStatus());

        log.info("SaaS renewal processed. Access granted through state: {} until: {}", member.getStatus(), member.getExpiryDate());

        // 🔥 NEW: Guarded Asynchronous Multi-Message Renewal Notification Engine
        final Long asyncMemberId = member.getId();
        final String asyncStatus = member.getStatus();

        if ("ACTIVE".equals(asyncStatus)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    // A lightweight micro-sleep window ensuring the database row has committed completely
                    Thread.sleep(300);

                    notificationTemplateRepository.findByName("MEMBER_RENEWAL_CONFIRMATION")
                            .ifPresent(template -> notificationService.sendNotification(asyncMemberId, template.getId()));

                    log.info("Asynchronous renewal confirmation message sent successfully for member: {}", asyncMemberId);
                } catch (Exception e) {
                    log.error("Guarded asynchronous renewal notification failed for member: {}", asyncMemberId, e);
                }
            });
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedMemberResponseDto getAllMembersByGym(
            Long gymId,
            int page,
            int size,
            String status,
            String search,
            String planName
    ) {

        log.info("Fetching members for gym {}", gymId);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        String statusFilter =
                (status == null
                        || status.isBlank()
                        || status.equalsIgnoreCase("ALL"))
                        ? null
                        : status.toUpperCase();

        String searchFilter =
                (search == null || search.isBlank())
                        ? null
                        : search.trim();

        String planFilter =
                (planName == null
                        || planName.isBlank()
                        || planName.equalsIgnoreCase("ALL"))
                        ? null
                        : planName;

        LocalDate today = LocalDate.now();

        Page<Member> memberPage = memberRepository.findAll(

                MemberSpecification.filterMembers(
                        gymId,
                        statusFilter,
                        searchFilter,
                        planFilter,
                        today
                ),

                pageable

        );

        Page<MemberListResponseDto> dtoPage = memberPage.map(this::convertToMemberListDto);

        long totalMembers =
                memberRepository.countTotalMembers(gymId);

        long activeMembers =
                memberRepository.countActiveMembers(
                        gymId,
                        today
                );

        long expiredMembers =
                memberRepository.countExpiredMembers(
                        gymId,
                        today
                );

        MemberStatsDto stats =
                MemberStatsDto.builder()
                        .totalMembers(totalMembers)
                        .activeMembers(activeMembers)
                        .expiredMembers(expiredMembers)
                        .build();

        return PagedMemberResponseDto.builder()
                .members(dtoPage.getContent())
                .page(dtoPage.getNumber())
                .size(dtoPage.getSize())
                .totalPages(dtoPage.getTotalPages())
                .totalMembers(dtoPage.getTotalElements())
                .stats(stats)
                .build();
    }


    @Override
    @Transactional
    public void deleteMember(Long memberId) {
        log.info("Soft-deleting member with id: {}", memberId);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new MemberNotFoundException("Member not found with id: " + memberId));

        // Manual Soft Delete
        member.setDeleted(true);

        // Just saving is enough; the record stays in DB but your
        // findWithFilters query will now ignore it.
        memberRepository.save(member);
    }


    @Override
    @Transactional
    public MemberResponse updateMember(Long id, MemberUpdateRequest request) {
        log.info("Updating member with id: {}", id);

        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new MemberNotFoundException("Member not found with id: " + id));

        member.setName(request.getName());
        member.setPhone(request.getPhone());
        member.setEmail(request.getEmail());
        member.setWeight(request.getWeight());
        member.setHeight(request.getHeight());
        member.setPermanentAddress(request.getPermanentAddress());
        member.setOccupation(request.getOccupation());
        member.setMedicalConditions(request.getMedicalConditions());
        member.setGender(request.getGender());
        member.setNotes(request.getNotes());

        if (request.getStatus() != null) {
            member.setStatus(request.getStatus());
        }

        Member updatedMember = memberRepository.save(member);
        return mapToResponse(updatedMember);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse getMemberById(Long id) {
        log.info("Fetching member profile for id={}", id);

        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new MemberNotFoundException("Member not found with id: " + id));

        // Fetch raw payments and map to DTO
        List<PaymentHistoryDTO> history = paymentService.getPaymentsForMember(member.getId())
                .stream()
                .map(p -> PaymentHistoryDTO.builder()
                        .id(p.getId())
                        .amount(p.getAmount())
                        .paymentMode(p.getPaymentMode())
                        .status(p.getStatus())
                        .transactionRef(p.getTransactionRef())
                        .createdAt(p.getCreatedAt())
                        .build())
                .toList();

        // 1. Fetch the subscription records from the database
        List<Subscription> subscriptions = subscriptionService.getSubscriptionsForMember(member.getId());

// 2. Map them cleanly to your DTO by looking up the plan names on the fly
        List<SubscriptionHistoryDTO> planHistory = subscriptions.stream()
                .map(s -> {
                    // Find the plan name by its ID, fallback to "Unknown Plan" if it can't be found
                    String actualPlanName = planRepository.findById(s.getPlanId())
                            .map(Plan::getName)
                            .orElse("Unknown Plan");

                    return SubscriptionHistoryDTO.builder()
                            .planName(actualPlanName) // Cleanly resolved plan name string
                            .startDate(s.getStartDate())
                            .endDate(s.getEndDate())
                            .status(s.getStatus())
                            .build();
                })
                .toList();

        // Build renewal options from PlanRepository
        List<RenewalOptionDTO> renewalOptions = planRepository.findByGymId(member.getGym().getId())
                .stream()
                .filter(Plan::isActive)
                .map(plan -> RenewalOptionDTO.builder()
                        .planId(plan.getId())
                        .name(plan.getName())
                        .price(plan.getPrice())
                        .durationInDays(plan.getDurationInDays())
                        .build())
                .toList();

        return MemberResponse.builder()
                .id(member.getId())
                .name(member.getName())
                .phone(member.getPhone())
                .email(member.getEmail())
                .bloodGroup(member.getBloodGroup())
                .weight(member.getWeight())
                .height(member.getHeight())
                .occupation(member.getOccupation())
                .permanentAddress(member.getPermanentAddress())
                .medicalConditions(member.getMedicalConditions())
                .status(member.getStatus())
                .registrationDate(member.getRegistrationDate())
                .expiryDate(member.getExpiryDate())
                .gender(member.getGender())
                .notes(member.getNotes())
                .profilePictureUrl(member.getProfilePictureUrl())
                .initialPayment(member.getInitialPayment())
                .planName(member.getCurrentPlan() != null ? member.getCurrentPlan().getName() : "No Active Plan")
                .checkInToken(member.getCheckInToken())
                .nextDueDate(member.getExpiryDate())
                // keep digital access pass link if required
               //.digitalAccessPassLink("https://gymflow.com/access/" + member.getCheckInToken())
                .paymentHistory(history)
                .planHistory(planHistory)
                .renewalOptions(renewalOptions)
                .build();
    }




    @Override
    public List<Member> searchMembers(Long gymId, String query) {
        log.info("Searching members in gymId: {} with query: {}", gymId, query);
        if (query == null || query.trim().length() < 2) {
            return Collections.emptyList();
        }
        return memberRepository.searchMembersByGym(gymId, query.trim());
    }

    @Override
    @Transactional
    public String updateProfilePicture(Long memberId, String profilePictureUrl) {
        log.info("Persisting profile picture URL link for member ID: {}", memberId);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new com.gymflow.gymflow.common.exception.MemberNotFoundException("Member not found with id: " + memberId));

        member.setProfilePictureUrl(profilePictureUrl);
        memberRepository.save(member);

        return profilePictureUrl;
    }

    private MemberResponse mapToResponse(Member member) {
        return MemberResponse.builder()
                .id(member.getId())
                .name(member.getName())
                .phone(member.getPhone())
                .email(member.getEmail())
                .status(member.getStatus())
                .bloodGroup(member.getBloodGroup())
                .weight(member.getWeight())
                .height(member.getHeight())
                .occupation(member.getOccupation())
                .permanentAddress(member.getPermanentAddress())
                .medicalConditions(member.getMedicalConditions())
                .registrationDate(member.getRegistrationDate())
                .gender(member.getGender())
                .notes(member.getNotes())
                .profilePictureUrl(member.getProfilePictureUrl())
                .expiryDate(member.getExpiryDate())
                .initialPayment(member.getInitialPayment())
                .planName(member.getCurrentPlan() != null ? member.getCurrentPlan().getName() : "No Active Plan")
                .checkInToken(member.getCheckInToken())
                .build();
    }


    private MemberListResponseDto convertToMemberListDto(Member member) {

        return MemberListResponseDto.builder()
                .id(member.getId())
                .name(member.getName())
                .phone(member.getPhone())
                .email(member.getEmail())
                .status(member.getStatus())
                .gender(member.getGender())
                .notes(member.getNotes())
                .profilePictureUrl(member.getProfilePictureUrl())
                .currentPlan(
                        member.getCurrentPlan() != null
                                ? member.getCurrentPlan().getName()
                                : null
                )
                .expiryDate(member.getExpiryDate())
                .createdAt(member.getCreatedAt())
                .build();
    }
}