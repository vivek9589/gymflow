package com.gymflow.gymflow.registration.mapper;

import com.gymflow.gymflow.member.dto.request.MemberJoinRequest;
import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMapper {

    public MemberJoinRequest toMemberJoinRequest(
            RegistrationRequest registration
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

        request.setProfilePictureUrl(
                registration.getProfilePictureUrl()
        );

        request.setGymId(
                registration.getGym().getId()
        );

        request.setPlanId(
                registration.getPlan().getId()
        );

        request.setInitialPayment(
                registration.getAmount()
        );

        request.setPaymentMode(
                registration.getPaymentMode()
        );

        request.setPaid(
                registration.getPaymentStatus().name().equals("PAID")
        );

        return request;

    }

}