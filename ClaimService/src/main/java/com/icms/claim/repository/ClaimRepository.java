package com.icms.claim.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.icms.claim.entity.Claim;

public interface ClaimRepository
extends JpaRepository<Claim, Long> {

boolean existsByClaimNumber(String claimNumber);

List<Claim> findByCustomerId(Long customerId);

List<Claim> findByPolicyId(Long policyId);
}
