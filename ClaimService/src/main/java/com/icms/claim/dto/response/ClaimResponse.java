package com.icms.claim.dto.response;

import com.icms.claim.enums.ClaimStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClaimResponse(

        Long id,

        String claimNumber,

        Long customerId,

        Long policyId,

        String claimType,

        BigDecimal claimAmount,

        String description,

        LocalDate incidentDate,

        ClaimStatus status,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}