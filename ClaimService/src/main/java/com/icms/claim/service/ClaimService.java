package com.icms.claim.service;

import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;

import java.util.List;

import org.springframework.security.core.Authentication;

public interface ClaimService {

    ClaimResponse createClaim(CreateClaimRequest request,
    		Authentication authentication);

    ClaimResponse getClaimById(Long id, Authentication authentication);

    List<ClaimResponse> getAllClaims();

    ClaimResponse updateClaim(
            Long id,
            UpdateClaimRequest request,
            Authentication authentication
    );

    ClaimResponse submitForReview(Long id,
    		Authentication authentication);

    ClaimResponse approveClaim(Long id);

    ClaimResponse rejectClaim(Long id);

    void deleteClaim(Long id, Authentication authentication);
}