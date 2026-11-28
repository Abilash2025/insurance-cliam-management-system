package com.icms.claim.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateClaimRequest(

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be positive")
        Long customerId,

        @NotNull(message = "Policy ID is required")
        @Positive(message = "Policy ID must be positive")
        Long policyId,

        @NotBlank(message = "Claim type is required")
        String claimType,

        @NotNull(message = "Claim amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Claim amount must be greater than zero"
        )
        BigDecimal claimAmount,

        @NotBlank(message = "Description is required")
        String description,

        @NotNull(message = "Incident date is required")
        @PastOrPresent(message = "Incident date cannot be in the future")
        LocalDate incidentDate
) {
}