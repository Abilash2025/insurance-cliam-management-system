package com.icms.policy.service;

import java.util.List;

import org.springframework.security.core.Authentication;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;

public interface PolicyService {

    PolicyResponse createPolicy(
            CreatePolicyRequest request,
            Authentication authentication
    );

    PolicyResponse getPolicyById(
            Long id,
            Authentication authentication
    );

    List<PolicyResponse> getAllPolicies();

    PolicyResponse requestPolicyUpdate(
            Long id,
            UpdatePolicyRequest request,
            Authentication authentication
    );

    PolicyResponse approvePolicyUpdate(Long id);

    PolicyResponse activatePolicy(Long id);

    PolicyResponse deactivatePolicy(Long id);

    void deletePolicy(Long id);
}