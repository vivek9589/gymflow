package com.gymflow.gymflow.member.controller;

import com.gymflow.gymflow.common.dto.ApiResponse;
import com.gymflow.gymflow.common.service.CloudinaryService;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.member.dto.request.MemberUpdateRequest;
import com.gymflow.gymflow.member.dto.request.RenewRequest;
import com.gymflow.gymflow.member.dto.response.MemberResponse;
import com.gymflow.gymflow.member.dto.response.PagedMemberResponseDto;
import com.gymflow.gymflow.member.entity.Member;
import com.gymflow.gymflow.member.service.MemberService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * REST controller for managing gym members.
 * Provides endpoints for registration, updates, deletion, and queries.
 */

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
@Slf4j
public class MemberController {

    private final MemberService memberService;
    private final CloudinaryService cloudinaryService;

    /**
     * Public endpoint for self-registration via QR Code.
     */
    @PostMapping(value = "/join", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<MemberResponse>> joinGym(
            @RequestPart("memberData") @Valid MemberJoinRequest request,
            @RequestPart(value = "file", required = false) MultipartFile file) {

        log.info("Received public registration for gym Id: {}, Name: {}, Has Image: {}",
                request.getGymId(), request.getName(), (file != null && !file.isEmpty()));

        // We now pass the file directly down into the service workflow
        MemberResponse response = memberService.registerMember(request, file);

        return ResponseEntity.ok(ApiResponse.success(response, "Welcome! Registration successful."));
    }


    @PostMapping("/renew")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<String>> renewMembership(
            @jakarta.validation.Valid @RequestBody RenewRequest request) {

        log.info("Processing flat renewal request payload for memberId={}", request.getMemberId());

        memberService.renewSubscription(
                request.getMemberId(),
                request.getPlanId(),
                request.getAmountPaid(),
                request.getPaymentMode(),
                request.getTransactionRef()
        );

        return ResponseEntity.ok(
                ApiResponse.success(null, "Membership renewed successfully")
        );
    }


    /**
     * Protected endpoint: Fetch all members of a gym.
     * Accessible only to OWNER role.
     */
    @GetMapping("/gym/{gymId}")
    public ResponseEntity<ApiResponse<PagedMemberResponseDto>> getMembers(

            @PathVariable Long gymId,

            @RequestParam(defaultValue = "0") int page,

            @RequestParam(defaultValue = "10") int size,

            @RequestParam(required = false) String status,

            @RequestParam(required = false) String search,

            @RequestParam(required = false) String planName
    ) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        memberService.getAllMembersByGym(
                                gymId,
                                page,
                                size,
                                status,
                                search,
                                planName
                        )
                )
        );
    }

    /**
     * Protected endpoint: Delete a member.
     * Accessible only to OWNER role.
     */
    @DeleteMapping("/{memberId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<Void>> deleteMember(@PathVariable Long memberId) {
        log.info("Request to delete member: {}", memberId);
        memberService.deleteMember(memberId);

        return ResponseEntity.ok(
                ApiResponse.<Void>builder()
                        .success(true)
                        .message("Member deactivated successfully")
                        .build()
        );
    }
    /**
     * Protected endpoint: Update member details.
     * Accessible only to OWNER role.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<MemberResponse>> updateMember(
            @PathVariable Long id,
            @Valid @RequestBody MemberUpdateRequest request) {
        log.info("Updating member with id: {}", id);
        MemberResponse updatedMember = memberService.updateMember(id, request);
        return ResponseEntity.ok(ApiResponse.success(updatedMember, "Member profile updated successfully."));
    }

    /**
     * Protected endpoint: Fetch member details by ID.
     * Accessible only to OWNER role.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<ApiResponse<MemberResponse>> getMemberById(@PathVariable Long id) {
        log.info("REST request to fetch member profile for id: {}", id);

        MemberResponse response = memberService.getMemberById(id);

        return ResponseEntity.ok(ApiResponse.success(response, "Member fetched successfully"));
    }


    @PatchMapping(value = "/{id}/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadProfilePicture(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {

        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Please provide a valid image file."));
        }

        // 1. Process file binary up to Cloudinary
        String uploadedUrl = cloudinaryService.uploadImage(file);

        // 2. Link the generated string to your member record matching the path parameter ID
        memberService.updateProfilePicture(id, uploadedUrl);

        // 3. Return response payload containing tracking variables
        return ResponseEntity.ok(Map.of(
                "message", "Profile picture updated successfully!",
                "profilePictureUrl", uploadedUrl
        ));
    }

}