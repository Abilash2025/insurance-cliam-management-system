package com.icms.policy.mapper;

import org.springframework.stereotype.Component;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.entity.Policy;

@Component
public class PolicyMapper {

    public Policy toEntity(CreatePolicyRequest request) {

        Policy policy = new Policy();

        policy.setCustomerId(request.getCustomerId());
        policy.setPolicyType(request.getPolicyType());
        policy.setPremiumAmount(request.getPremiumAmount());
        policy.setCoverageAmount(request.getCoverageAmount());
        policy.setStartDate(request.getStartDate());
        policy.setEndDate(request.getEndDate());

        return policy;
    }

    public void updateEntity(
            Policy policy,
            UpdatePolicyRequest request
    ) {

        policy.setPolicyType(request.getPolicyType());
        policy.setPremiumAmount(request.getPremiumAmount());
        policy.setCoverageAmount(request.getCoverageAmount());
        policy.setStartDate(request.getStartDate());
        policy.setEndDate(request.getEndDate());
    }

    public PolicyResponse toResponse(Policy policy) {

        return new PolicyResponse(
                policy.getId(),
                policy.getPolicyNumber(),
                policy.getCustomerId(),
                policy.getPolicyType(),
                policy.getPremiumAmount(),
                policy.getCoverageAmount(),
                policy.getStartDate(),
                policy.getEndDate(),
                policy.getStatus(),
                policy.getCreatedAt(),
                policy.getUpdatedAt()
        );
    }
}