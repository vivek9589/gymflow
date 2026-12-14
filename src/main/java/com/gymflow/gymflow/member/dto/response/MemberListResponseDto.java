package com.gymflow.gymflow.member.dto.response;

import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.member.enums.MemberStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Setter
@NoArgsConstructor
@AllArgsConstructor // Gives @Builder the exact constructor it needs for all fields
@Builder
public class MemberListResponseDto {

    @Getter private Long id;
    @Getter private String name;
    @Getter private String phone;
    @Getter private String email;
    @Getter private String currentPlan;
    @Getter private LocalDate expiryDate;
    @Getter private LocalDateTime createdAt;

    @Getter private Gender gender;
    @Getter private String notes;
    @Getter private String profilePictureUrl;

    private MemberStatus memberStatus;

    // Custom getter that overrides the status field serialization dynamically
    public MemberStatus getStatus() {
        if (this.expiryDate != null && this.expiryDate.isBefore(LocalDate.now())) {
            return MemberStatus.EXPIRED;
        }
        return this.memberStatus;
    }
}