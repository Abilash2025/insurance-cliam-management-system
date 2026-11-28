package com.icms.policy.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreatePolicyRequest{

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be positive")
        Long customerId;

        @NotBlank(message = "Policy type is required")
        String policyType;

        @NotNull(message = "Premium amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Premium amount must be greater than zero"
        )
        BigDecimal premiumAmount;

        @NotNull(message = "Coverage amount is required")
        @DecimalMin(
                value = "0.01",
                message = "Coverage amount must be greater than zero"
        )
        BigDecimal coverageAmount;

        @NotNull(message = "Start date is required")
        LocalDate startDate;

        @NotNull(message = "End date is required")
        LocalDate endDate;

		

		public CreatePolicyRequest(
				@NotNull(message = "Customer ID is required") @Positive(message = "Customer ID must be positive") Long customerId,
				@NotBlank(message = "Policy type is required") String policyType,
				@NotNull(message = "Premium amount is required") @DecimalMin(value = "0.01", message = "Premium amount must be greater than zero") BigDecimal premiumAmount,
				@NotNull(message = "Coverage amount is required") @DecimalMin(value = "0.01", message = "Coverage amount must be greater than zero") BigDecimal coverageAmount,
				@NotNull(message = "Start date is required") LocalDate startDate,
				@NotNull(message = "End date is required") LocalDate endDate) {
			super();
			this.customerId = customerId;
			this.policyType = policyType;
			this.premiumAmount = premiumAmount;
			this.coverageAmount = coverageAmount;
			this.startDate = startDate;
			this.endDate = endDate;
		}

		public Long getCustomerId() {
			return customerId;
		}

		public void setCustomerId(Long customerId) {
			this.customerId = customerId;
		}

		public String getPolicyType() {
			return policyType;
		}

		public void setPolicyType(String policyType) {
			this.policyType = policyType;
		}

		public BigDecimal getPremiumAmount() {
			return premiumAmount;
		}

		public void setPremiumAmount(BigDecimal premiumAmount) {
			this.premiumAmount = premiumAmount;
		}

		public BigDecimal getCoverageAmount() {
			return coverageAmount;
		}

		public void setCoverageAmount(BigDecimal coverageAmount) {
			this.coverageAmount = coverageAmount;
		}

		public LocalDate getStartDate() {
			return startDate;
		}

		public void setStartDate(LocalDate startDate) {
			this.startDate = startDate;
		}

		public LocalDate getEndDate() {
			return endDate;
		}

		public void setEndDate(LocalDate endDate) {
			this.endDate = endDate;
		}

        
}