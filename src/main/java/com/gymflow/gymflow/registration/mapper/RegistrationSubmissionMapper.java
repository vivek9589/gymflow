package com.gymflow.gymflow.registration.mapper;


import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.registration.dto.request.RegistrationSubmissionRequest;
import com.gymflow.gymflow.registration.entity.RegistrationRequest;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import org.springframework.stereotype.Component;

@Component
public class RegistrationSubmissionMapper {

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
                .gym(gym)
                .plan(plan)
                .profilePictureUrl(profilePictureUrl)

                // Payment
                .paymentMode(request.getPaymentMode())
                .paidAmount(plan.getPrice())
                .paymentStatus(PaymentStatus.NOT_PAID)

                // Registration
                .registrationStatus(RegistrationStatus.PENDING)

                .build();
    }
}