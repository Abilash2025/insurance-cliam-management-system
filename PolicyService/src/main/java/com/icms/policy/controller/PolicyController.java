package com.icms.policy.controller;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.ApiResponse;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.service.PolicyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/policies")

public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> createPolicy(
            @Valid @RequestBody CreatePolicyRequest request,
            Authentication authentication
    ) {

        PolicyResponse response =
                policyService.createPolicy(request, authentication);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Policy created successfully",
                                response
                        )
                );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'CLAIMS_OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> getPolicyById(
            @PathVariable Long id,
            Authentication authentication
    ) {

        PolicyResponse response =
                policyService.getPolicyById(id, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Policy retrieved successfully",
                        response
                )
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<PolicyResponse>>> getAllPolicies() {

        List<PolicyResponse> response =
                policyService.getAllPolicies();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Policies retrieved successfully",
                        response
                )
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PolicyResponse>> requestPolicyUpdate(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePolicyRequest request,
            Authentication authentication) {

        PolicyResponse response =
                policyService.requestPolicyUpdate(
                        id,
                        request,
                        authentication
                );

        return ResponseEntity.ok(
        		ApiResponse.success(
        				"Update requested successfully",
        				response)
        		);
    }
    
    @PatchMapping("/{id}/approve-update")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> approvePolicyUpdate(
            @PathVariable Long id) {

        PolicyResponse response =
                policyService.approvePolicyUpdate(id);

        return ResponseEntity.ok(
        		ApiResponse.success(
        				"Update approved successfully",
        				response)
        		);
    }
    
    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> activatePolicy(
            @PathVariable Long id
    ) {

        PolicyResponse response =
                policyService.activatePolicy(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Policy activated successfully",
                        response
                )
        );
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PolicyResponse>> deactivatePolicy(
            @PathVariable Long id
    ) {

        PolicyResponse response =
                policyService.deactivatePolicy(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Policy deactivated successfully",
                        response
                )
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deletePolicy(
            @PathVariable Long id
    ) {

        policyService.deletePolicy(id);

        return ResponseEntity.noContent().build();
    }
    

}