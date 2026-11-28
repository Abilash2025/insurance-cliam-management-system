package com.icms.claim.mapper;

import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.entity.Claim;
import org.springframework.stereotype.Component;

@Component
public class ClaimMapper {

    public Claim toEntity(CreateClaimRequest request) {

        Claim claim = new Claim();

        claim.setCustomerId(request.customerId());
        claim.setPolicyId(request.policyId());
        claim.setClaimType(request.claimType());
        claim.setClaimAmount(request.claimAmount());
        claim.setDescription(request.description());
        claim.setIncidentDate(request.incidentDate());

        return claim;
    }

    public void updateEntity(
            Claim claim,
            UpdateClaimRequest request
    ) {

        claim.setClaimType(request.claimType());
        claim.setClaimAmount(request.claimAmount());
        claim.setDescription(request.description());
        claim.setIncidentDate(request.incidentDate());
    }

    public ClaimResponse toResponse(Claim claim) {

        return new ClaimResponse(
                claim.getId(),
                claim.getClaimNumber(),
                claim.getCustomerId(),
                claim.getPolicyId(),
                claim.getClaimType(),
                claim.getClaimAmount(),
                claim.getDescription(),
                claim.getIncidentDate(),
                claim.getStatus(),
                claim.getCreatedAt(),
                claim.getUpdatedAt()
        );
    }
}