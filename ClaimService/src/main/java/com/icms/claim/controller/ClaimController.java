package com.icms.claim.controller;

import com.icms.claim.dto.response.ApiResponse;
import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    // ============================================================
    // CREATE
    // ============================================================

    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<ClaimResponse>> createClaim(
            @Valid @RequestBody CreateClaimRequest request,
            Authentication authentication
    ) {

        ClaimResponse response =
                claimService.createClaim(request, authentication);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Claim created successfully",
                        response
                ));
    }


    // ============================================================
    // GET BY ID
    // ============================================================
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIMS_OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ClaimResponse>> getClaimById(
            @PathVariable Long id,
            Authentication authentication) {

        ClaimResponse response =
                claimService.getClaimById(id, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claim fetched successfully",
                        response
                )
        );
    }


    // ============================================================
    // GET ALL
    // ============================================================
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ClaimResponse>>> getAllClaims() {

        List<ClaimResponse> response =
                claimService.getAllClaims();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claims retrieved successfully",
                        response
                )
        );
    }


    // ============================================================
    // UPDATE
    // ============================================================
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ClaimResponse>> updateClaim(
            @PathVariable Long id,
            @Valid @RequestBody UpdateClaimRequest request,
            Authentication authentication) {

        ClaimResponse response =
                claimService.updateClaim(id, request, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claim updated successfully",
                        response
                )
        );
    }


    // ============================================================
    // SUBMIT FOR REVIEW
    // ============================================================
    @PatchMapping("/{id}/submit")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ClaimResponse>> submitForReview(
            @PathVariable Long id,
            Authentication authentication) {

        ClaimResponse response =
                claimService.submitForReview(id, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claim submitted for review",
                        response
                )
        );
    }


    // ============================================================
    // APPROVE
    // ============================================================
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'ADMIN')")
    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<ClaimResponse>> approveClaim(
            @PathVariable Long id
    ) {

        ClaimResponse response =
                claimService.approveClaim(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claim approved successfully",
                        response
                )
        );
    }


    // ============================================================
    // REJECT
    // ============================================================
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'ADMIN')")
    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<ClaimResponse>> rejectClaim(
            @PathVariable Long id
    ) {

        ClaimResponse response =
                claimService.rejectClaim(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Claim rejected successfully",
                        response
                )
        );
    }


    // ============================================================
    // DELETE
    // ============================================================
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteClaim(
            @PathVariable Long id,
            Authentication authentication) {

        claimService.deleteClaim(id, authentication);

        return ResponseEntity.noContent().build();
    }
}