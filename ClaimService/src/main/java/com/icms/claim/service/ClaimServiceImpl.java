package com.icms.claim.service;

import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.entity.Claim;
import com.icms.claim.enums.ClaimStatus;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.exception.AccessDeniedException;
import com.icms.claim.exception.ClaimNotFoundException;
import com.icms.claim.exception.CustomerNotFoundException;
import com.icms.claim.exception.InvalidClaimException;
import com.icms.claim.exception.PolicyNotFoundException;
import com.icms.claim.event.ClaimEventPublisher;
import com.icms.claim.mapper.ClaimMapper;
import com.icms.claim.repository.ClaimRepository;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;
import com.icms.claim.security.ClaimAuthorizationService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ClaimServiceImpl implements ClaimService {

    private final ClaimRepository claimRepository;
    private final CustomerCacheRepository customerCacheRepository;
    private final PolicyCacheRepository policyCacheRepository;
    private final ClaimMapper claimMapper;
    private final ClaimEventPublisher claimEventPublisher;
    private final ClaimAuthorizationService claimAuthorizationService;
    
    public ClaimServiceImpl(
            ClaimRepository claimRepository,
            CustomerCacheRepository customerCacheRepository,
            PolicyCacheRepository policyCacheRepository,
            ClaimMapper claimMapper,
            ClaimEventPublisher claimEventPublisher,
            ClaimAuthorizationService claimAuthorizationService
    ) {
        this.claimRepository = claimRepository;
        this.customerCacheRepository = customerCacheRepository;
        this.policyCacheRepository = policyCacheRepository;
        this.claimMapper = claimMapper;
        this.claimEventPublisher = claimEventPublisher;
        this.claimAuthorizationService = claimAuthorizationService;

    }

    // ============================================================
    // CREATE
    // ============================================================

    @Override
    @Transactional
    public ClaimResponse createClaim(CreateClaimRequest request, Authentication authentication) {
    	
    	if (!claimAuthorizationService.canCreateForCustomer(
    	        request.customerId(),
    	        authentication)) {

    	    throw new AccessDeniedException(
    	            "You are not authorized to create a claim for this customer"
    	    );
    	}
    	
        CustomerCache customer = getCustomer(request.customerId());

        PolicyCache policy = getPolicy(request.policyId());

        validatePolicyOwnership(
                policy,
                request.customerId()
        );

        validatePolicyIsActive(policy);

        validateIncidentDate(
                request.incidentDate(),
                policy
        );

        validateClaimAmount(
                request.claimAmount(),
                policy
        );

        Claim claim = claimMapper.toEntity(request);

        claim.setClaimNumber(generateClaimNumber());
        claim.setStatus(ClaimStatus.SUBMITTED);

        Claim savedClaim = claimRepository.save(claim);

        claimEventPublisher.publishClaimCreated(
                savedClaim,
                customer,
                policy
        );

        return claimMapper.toResponse(savedClaim);
    }


    // ============================================================
    // GET BY ID
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public ClaimResponse getClaimById(Long id, Authentication authentication) {

        Claim claim = getClaim(id);

        if (!claimAuthorizationService.canAccess(
                claim,
                authentication)) {

            throw new AccessDeniedException(
                    "You are not authorized to access this claim"
            );
        }
        
        return claimMapper.toResponse(claim);
    }


    // ============================================================
    // GET ALL
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getAllClaims() {

        return claimRepository.findAll()
                .stream()
                .map(claimMapper::toResponse)
                .toList();
    }


    // ============================================================
    // UPDATE
    // ============================================================

    @Override
    @Transactional
    public ClaimResponse updateClaim(
            Long id,
            UpdateClaimRequest request,
            Authentication authentication
    ) {

        Claim claim = getClaim(id);
        
        if (!claimAuthorizationService.canAccess(
                claim,
                authentication)) {

            throw new AccessDeniedException(
                    "You are not authorized to update this claim"
            );
        }

        validateClaimCanBeUpdated(claim);

        CustomerCache customer =
                getCustomer(claim.getCustomerId());

        PolicyCache policy =
                getPolicy(claim.getPolicyId());

        validatePolicyIsActive(policy);

        validateIncidentDate(
                request.incidentDate(),
                policy
        );

        validateClaimAmount(
                request.claimAmount(),
                policy
        );

        claimMapper.updateEntity(
                claim,
                request
        );

        Claim updatedClaim =
                claimRepository.save(claim);

        claimEventPublisher.publishClaimUpdated(
                updatedClaim,
                customer,
                policy
        );

        return claimMapper.toResponse(updatedClaim);
    }


    // ============================================================
    // SUBMIT FOR REVIEW
    // ============================================================

    @Override
    @Transactional
    public ClaimResponse submitForReview(Long id, Authentication authentication) {

        Claim claim = getClaim(id);
        
        if (!claimAuthorizationService.canAccess(
                claim,
                authentication)) {

            throw new AccessDeniedException(
                    "You are not authorized to submit this claim"
            );
        }

        validateStatus(
                claim,
                ClaimStatus.SUBMITTED
        );

        String oldStatus =
                claim.getStatus().name();

        claim.setStatus(
                ClaimStatus.UNDER_REVIEW
        );

        Claim updatedClaim =
                claimRepository.save(claim);

        publishStatusChangedEvent(
                updatedClaim,
                oldStatus
        );

        return claimMapper.toResponse(updatedClaim);
    }


    // ============================================================
    // APPROVE
    // ============================================================

    @Override
    @Transactional
    public ClaimResponse approveClaim(Long id) {

        Claim claim = getClaim(id);

        validateStatus(
                claim,
                ClaimStatus.UNDER_REVIEW
        );

        String oldStatus =
                claim.getStatus().name();

        claim.setStatus(
                ClaimStatus.APPROVED
        );

        Claim updatedClaim =
                claimRepository.save(claim);

        publishStatusChangedEvent(
                updatedClaim,
                oldStatus
        );

        return claimMapper.toResponse(updatedClaim);
    }


    // ============================================================
    // REJECT
    // ============================================================

    @Override
    @Transactional
    public ClaimResponse rejectClaim(Long id) {

        Claim claim = getClaim(id);

        validateStatus(
                claim,
                ClaimStatus.UNDER_REVIEW
        );

        String oldStatus =
                claim.getStatus().name();

        claim.setStatus(
                ClaimStatus.REJECTED
        );

        Claim updatedClaim =
                claimRepository.save(claim);

        publishStatusChangedEvent(
                updatedClaim,
                oldStatus
        );

        return claimMapper.toResponse(updatedClaim);
    }


    // ============================================================
    // DELETE
    // ============================================================

    @Override
    @Transactional
    public void deleteClaim(Long id, Authentication authentication) {

        Claim claim = getClaim(id);
        
        if (!claimAuthorizationService.canAccess(
                claim,
                authentication)) {

            throw new AccessDeniedException(
                    "You are not authorized to delete this claim"
            );
        }

        if (claim.getStatus() == ClaimStatus.APPROVED) {

            throw new InvalidClaimException(
                    "Approved claims cannot be deleted"
            );
        }

        claimRepository.delete(claim);
    }


    // ============================================================
    // COMMON HELPERS
    // ============================================================

    private Claim getClaim(Long id) {

        return claimRepository.findById(id)
                .orElseThrow(() ->
                        new ClaimNotFoundException(
                                "Claim not found: " + id
                        )
                );
    }


    private CustomerCache getCustomer(Long customerId) {

        return customerCacheRepository
                .findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer not found: "
                                        + customerId
                        )
                );
    }


    private PolicyCache getPolicy(Long policyId) {

        return policyCacheRepository
                .findById(policyId)
                .orElseThrow(() ->
                        new PolicyNotFoundException(
                                "Policy not found: "
                                        + policyId
                        )
                );
    }


    // ============================================================
    // BUSINESS VALIDATIONS
    // ============================================================

    private void validatePolicyOwnership(
            PolicyCache policy,
            Long customerId
    ) {

        if (!policy.getCustomerId().equals(customerId)) {

            throw new InvalidClaimException(
                    "Policy does not belong to the customer"
            );
        }
    }


    private void validatePolicyIsActive(
            PolicyCache policy
    ) {

        if (!"ACTIVE".equalsIgnoreCase(
                policy.getStatus()
        )) {

            throw new InvalidClaimException(
                    "Claims can only be created or updated "
                            + "for an active policy"
            );
        }
    }


    private void validateIncidentDate(
            LocalDate incidentDate,
            PolicyCache policy
    ) {

        if (incidentDate.isBefore(policy.getStartDate())
                || incidentDate.isAfter(policy.getEndDate())) {

            throw new InvalidClaimException(
                    "Incident date must fall within "
                            + "the policy coverage period"
            );
        }
    }


    private void validateClaimAmount(
            java.math.BigDecimal claimAmount,
            PolicyCache policy
    ) {

        if (claimAmount.compareTo(
                policy.getCoverageAmount()
        ) > 0) {

            throw new InvalidClaimException(
                    "Claim amount cannot exceed "
                            + "the policy coverage amount"
            );
        }
    }


    private void validateClaimCanBeUpdated(
            Claim claim
    ) {

        if (claim.getStatus() != ClaimStatus.SUBMITTED) {

            throw new InvalidClaimException(
                    "Only submitted claims can be updated"
            );
        }
    }


    private void validateStatus(
            Claim claim,
            ClaimStatus expectedStatus
    ) {

        if (claim.getStatus() != expectedStatus) {

            throw new InvalidClaimException(
                    "Claim must be in "
                            + expectedStatus
                            + " status"
            );
        }
    }


    // ============================================================
    // EVENT HANDLING
    // ============================================================

    private void publishStatusChangedEvent(
            Claim claim,
            String oldStatus
    ) {

        CustomerCache customer =
                getCustomer(claim.getCustomerId());

        PolicyCache policy =
                getPolicy(claim.getPolicyId());

        claimEventPublisher.publishClaimStatusChanged(
                claim,
                customer,
                policy,
                oldStatus
        );
    }


    // ============================================================
    // TEMPORARY NUMBER GENERATION
    // ============================================================

    private String generateClaimNumber() {

        return String.format(
                "CLM-%06d",
                claimRepository.count() + 1
        );
    }
}