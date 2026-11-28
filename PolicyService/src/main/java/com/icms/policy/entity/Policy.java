package com.icms.policy.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.icms.policy.enums.PolicyStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "policies",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "policyNumber")
        }
)
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
    	    name = "policy_number",
    	    nullable = false,
    	    unique = true,
    	    updatable = false
    	)
    private String policyNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "policy_type", nullable = false)
    private String policyType;

    @Column(name = "premium_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal premiumAmount;

    @Column(name = "coverage_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal coverageAmount;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;
    
    @Column(name = "pending_policy_type")
    private String pendingPolicyType;

    @Column(name = "pending_premium_amount")
    private BigDecimal pendingPremiumAmount;

    @Column(name = "pending_coverage_amount")
    private BigDecimal pendingCoverageAmount;

    @Column(name = "pending_start_date")
    private LocalDate pendingStartDate;

    @Column(name = "pending_end_date")
    private LocalDate pendingEndDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PolicyStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (status == null) {
            status = PolicyStatus.WAITING_FOR_ACTIVATION;
        }
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = LocalDateTime.now();
    }

    public Policy() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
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

    public PolicyStatus getStatus() {
        return status;
    }

    public void setStatus(PolicyStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

	public String getPendingPolicyType() {
		return pendingPolicyType;
	}

	public void setPendingPolicyType(String pendingPolicyType) {
		this.pendingPolicyType = pendingPolicyType;
	}

	public BigDecimal getPendingPremiumAmount() {
		return pendingPremiumAmount;
	}

	public void setPendingPremiumAmount(BigDecimal pendingPremiumAmount) {
		this.pendingPremiumAmount = pendingPremiumAmount;
	}

	public BigDecimal getPendingCoverageAmount() {
		return pendingCoverageAmount;
	}

	public void setPendingCoverageAmount(BigDecimal pendingCoverageAmount) {
		this.pendingCoverageAmount = pendingCoverageAmount;
	}

	public LocalDate getPendingStartDate() {
		return pendingStartDate;
	}

	public void setPendingStartDate(LocalDate pendingStartDate) {
		this.pendingStartDate = pendingStartDate;
	}

	public LocalDate getPendingEndDate() {
		return pendingEndDate;
	}

	public void setPendingEndDate(LocalDate pendingEndDate) {
		this.pendingEndDate = pendingEndDate;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
    
    
}
