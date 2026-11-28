package com.icms.policy.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.icms.policy.enums.PolicyStatus;

public record PolicyResponse(

        Long id,

        String policyNumber,

        Long customerId,

        String policyType,

        BigDecimal premiumAmount,

        BigDecimal coverageAmount,

        LocalDate startDate,

        LocalDate endDate,

        PolicyStatus status,

        LocalDateTime createdAt,

        LocalDateTime updatedAt
) {
}
