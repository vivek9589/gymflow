package com.gymflow.gymflow.registration.enums;


import java.util.List;

public enum RegistrationStatus {

    PENDING,

    APPROVED,

    REJECTED,

    EXPIRED;

    public static List<RegistrationStatus> activeStatuses() {
        return List.of(PENDING);
    }

}