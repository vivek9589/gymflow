package com.gymflow.gymflow.member.service;

import com.gymflow.gymflow.member.dto.request.MemberCreationRequest;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.member.dto.request.MemberUpdateRequest;
import com.gymflow.gymflow.member.dto.response.MemberResponse;
import com.gymflow.gymflow.member.dto.response.PagedMemberResponseDto;
import com.gymflow.gymflow.member.entity.Member;
import com.gymflow.gymflow.payment.enums.PaymentMode;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface MemberService {

//    MemberResponse createMember(
//            MemberCreationRequest request
//    );

    MemberResponse registerMember(MemberJoinRequest request, MultipartFile file);

    MemberResponse registerMember(MemberJoinRequest request);

    void renewSubscription(Long memberId, Long planId,
                           BigDecimal amountPaid,
                           PaymentMode paymentMode,
                           String transactionRef);

    PagedMemberResponseDto getAllMembersByGym(
            Long gymId,
            int page,
            int size,
            String status,
            String search,
            String planName
    );
    void deleteMember(Long memberId);
    MemberResponse updateMember(Long id, MemberUpdateRequest request);

    MemberResponse getMemberById(Long id);

    List<Member> searchMembers(Long gymId, String query);

    String updateProfilePicture(Long memberId, String profilePictureUrl);
}