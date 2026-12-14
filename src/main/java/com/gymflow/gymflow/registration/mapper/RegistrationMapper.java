package com.gymflow.gymflow.registration.mapper;

import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.registration.dto.request.RegistrationApprovalRequest;
import com.gymflow.gymflow.registration.dto.request.RegistrationSubmissionRequest;
import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMapper {

    public RegistrationRequest toEntity(
            RegistrationSubmissionRequest request,
            Gym gym,
            Plan plan,
            String profilePictureUrl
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

                .notes(request.getNotes())

                .profilePictureUrl(profilePictureUrl)

                .gym(gym)

                .plan(plan)

                .paymentMode(request.getPaymentMode())

                .build();

    }

    public MemberJoinRequest toMemberJoinRequest(
            RegistrationRequest registration,
            RegistrationApprovalRequest approval
    ) {

        MemberJoinRequest request = new MemberJoinRequest();

        request.setName(registration.getName());
        request.setPhone(registration.getPhone());
        request.setEmail(registration.getEmail());

        request.setGender(registration.getGender());

        request.setDob(registration.getDob());

        request.setBloodGroup(registration.getBloodGroup());

        request.setHeight(registration.getHeight());

        request.setWeight(registration.getWeight());

        request.setOccupation(registration.getOccupation());

        request.setFatherName(registration.getFatherName());

        request.setPermanentAddress(
                registration.getPermanentAddress()
        );

        request.setMedicalConditions(
                registration.getMedicalConditions()
        );

        request.setNotes(
                registration.getNotes()
        );

        request.setProfilePictureUrl(
                registration.getProfilePictureUrl()
        );

        request.setGymId(
                registration.getGym().getId()
        );

        request.setPlanId(
                registration.getPlan().getId()
        );

        request.setPaymentMode(
                approval.getPaymentMode()
        );

        request.setPaidAmount(
                approval.getPaidAmount()
        );

        request.setTransactionReference(
                approval.getTransactionReference()
        );

        request.setStartDate(
                approval.getStartDate()
        );

        return request;

    }

}