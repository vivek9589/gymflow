package com.gymflow.gymflow.registration.mapper;

import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import org.springframework.stereotype.Component;

@Component
public class RegistrationToMemberMapper {

    /**
     * Converts an approved RegistrationRequest into
     * MemberJoinRequest so that the MemberService can
     * create a new member without duplicating mapping logic.
     */
    public MemberJoinRequest toMemberJoinRequest(
            RegistrationRequest registration
    ) {

        MemberJoinRequest request = new MemberJoinRequest();

        // ==========================================================
        // Personal Details
        // ==========================================================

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

        // ==========================================================
        // Membership
        // ==========================================================

        request.setGymId(
                registration.getGym().getId()
        );

        request.setPlanId(
                registration.getPlan().getId()
        );

        // ==========================================================
        // Payment
        // ==========================================================

        request.setPaidAmount(
                registration.getPaidAmount()
        );

        request.setPaymentMode(
                registration.getPaymentMode()
        );

        request.setTransactionReference(
                registration.getTransactionReference()
        );

        return request;
    }

}