package com.gymflow.gymflow.registration.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class RegistrationPageResponse {

    private List<RegistrationListResponse> registrations;

    private long totalElements;

    private int totalPages;

    private int currentPage;

    private boolean first;

    private boolean last;

}