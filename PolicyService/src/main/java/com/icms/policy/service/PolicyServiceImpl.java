package com.icms.policy.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.entity.CustomerCache;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.event.PolicyEventPublisher;
import com.icms.policy.exception.AccessDeniedException;
import com.icms.policy.exception.CustomerNotFoundException;
import com.icms.policy.exception.PolicyNotFoundException;
import com.icms.policy.mapper.PolicyMapper;
import com.icms.policy.repository.CustomerCacheRepository;
import com.icms.policy.repository.PolicyRepository;
import com.icms.policy.security.PolicyAuthorizationService;

import jakarta.transaction.Transactional;

@Service
public class PolicyServiceImpl implements PolicyService {

    private final PolicyRepository policyRepository;
    private final CustomerCacheRepository customerCacheRepository;
    private final PolicyMapper policyMapper;
    private final PolicyEventPublisher policyEventPublisher;
    private final PolicyNumberGenerator policyNumberGenerator;
    private final PolicyAuthorizationService policyAuthorizationService;

    public PolicyServiceImpl(
            PolicyRepository policyRepository,
            CustomerCacheRepository customerCacheRepository,
            PolicyMapper policyMapper,
            PolicyEventPublisher policyEventPublisher,
            PolicyNumberGenerator policyNumberGenerator,
            PolicyAuthorizationService policyAuthorizationService
    ) {
        this.policyRepository = policyRepository;
        this.customerCacheRepository = customerCacheRepository;
        this.policyMapper = policyMapper;
        this.policyEventPublisher = policyEventPublisher;
        this.policyNumberGenerator = policyNumberGenerator;
        this.policyAuthorizationService = policyAuthorizationService;
    }

    @Override
    @Transactional
    public PolicyResponse createPolicy(
            CreatePolicyRequest request,
            Authentication authentication
    ) {
    	
    	if (!policyAuthorizationService.canCreatePolicy(
    	        request.getCustomerId(),
    	        authentication
    	)) {
    	    throw new AccessDeniedException(
    	            "You are not authorized to create a policy for this customer"
    	    );
    	}
    	
        validateDates(
                request.getStartDate(),
                request.getEndDate()
        );

        CustomerCache customer =
                customerCacheRepository.findById(request.getCustomerId())
                        .orElseThrow(() ->
                                new CustomerNotFoundException(
                                        "Customer with id "
                                                + request.getCustomerId()
                                                + " was not found"
                                )
                        );

        Policy policy = policyMapper.toEntity(request);

        policy.setPolicyNumber(generatePolicyNumber());

        /*
         * New policies require administrative activation.
         */
        policy.setStatus(PolicyStatus.WAITING_FOR_ACTIVATION);

        Policy savedPolicy = policyRepository.save(policy);

        policyEventPublisher.publishPolicyCreated(
                savedPolicy,
                customer
        );

        return policyMapper.toResponse(savedPolicy);
    }

    @Override
    @Transactional
    public PolicyResponse getPolicyById(
            Long id,
            Authentication authentication
    ) {

        Policy policy = findPolicyById(id);
        
        if (!policyAuthorizationService.canAccessPolicy(
                policy,
                authentication
        )) {
            throw new AccessDeniedException(
                    "You are not authorized to access this policy"
            );
        }

        return policyMapper.toResponse(policy);
    }

    @Override
    @Transactional
    public List<PolicyResponse> getAllPolicies() {

        return policyRepository.findAll()
                .stream()
                .map(policyMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public PolicyResponse requestPolicyUpdate(
            Long id,
            UpdatePolicyRequest request,
            Authentication authentication
    ) {

        validateDates(
                request.getStartDate(),
                request.getEndDate()
        );

        Policy policy = findPolicyById(id);
        
        if (!policyAuthorizationService.canRequestUpdate(
                policy,
                authentication
        )) {
            throw new AccessDeniedException(
                    "You are not authorized to request an update for this policy"
            );
        }
        /*
         * Only ACTIVE policies can enter the
         * UPDATE_REQUESTED state.
         */
        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active policies can be updated"
            );
        }

        /*
         * Do NOT modify the actual policy fields.
         *
         * Store the requested changes separately.
         */
        policy.setPendingPolicyType(
                request.getPolicyType()
        );

        policy.setPendingPremiumAmount(
                request.getPremiumAmount()
        );

        policy.setPendingCoverageAmount(
                request.getCoverageAmount()
        );

        policy.setPendingStartDate(
                request.getStartDate()
        );

        policy.setPendingEndDate(
                request.getEndDate()
        );

        policy.setStatus(
                PolicyStatus.UPDATE_REQUESTED
        );

        Policy savedPolicy =
                policyRepository.save(policy);

        CustomerCache customer =
                customerCacheRepository.findById(
                        policy.getCustomerId()
                ).orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer with id "
                                        + policy.getCustomerId()
                                        + " was not found"
                        )
                );

        policyEventPublisher.publishPolicyUpdateRequested(
                savedPolicy,
                customer
        );

        return policyMapper.toResponse(savedPolicy);
    }

    @Override
    @Transactional
    public PolicyResponse approvePolicyUpdate(Long id) {

        Policy policy = findPolicyById(id);

        /*
         * Only policies waiting for update approval
         * can be approved.
         */
        if (policy.getStatus()
                != PolicyStatus.UPDATE_REQUESTED) {

            throw new IllegalStateException(
                    "Only policies with an update request "
                            + "can be approved"
            );
        }

        /*
         * Apply pending values to the actual policy.
         */
        policy.setPolicyType(
                policy.getPendingPolicyType()
        );

        policy.setPremiumAmount(
                policy.getPendingPremiumAmount()
        );

        policy.setCoverageAmount(
                policy.getPendingCoverageAmount()
        );

        policy.setStartDate(
                policy.getPendingStartDate()
        );

        policy.setEndDate(
                policy.getPendingEndDate()
        );

        /*
         * Clear pending values after approval.
         */
        policy.setPendingPolicyType(null);
        policy.setPendingPremiumAmount(null);
        policy.setPendingCoverageAmount(null);
        policy.setPendingStartDate(null);
        policy.setPendingEndDate(null);

        policy.setStatus(
                PolicyStatus.ACTIVE
        );

        Policy savedPolicy =
                policyRepository.save(policy);

        CustomerCache customer =
                customerCacheRepository.findById(
                        policy.getCustomerId()
                ).orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer with id "
                                        + policy.getCustomerId()
                                        + " was not found"
                        )
                );

        policyEventPublisher.publishPolicyUpdated(
                savedPolicy,
                customer
        );

        return policyMapper.toResponse(savedPolicy);
    }

    @Override
    @Transactional
    public PolicyResponse activatePolicy(Long id) {

        Policy policy = findPolicyById(id);

        /*
         * Only newly created policies can be activated.
         */
        if (policy.getStatus()
                != PolicyStatus.WAITING_FOR_ACTIVATION) {

            throw new IllegalStateException(
                    "Only policies waiting for activation "
                            + "can be activated"
            );
        }

        PolicyStatus oldStatus = policy.getStatus();

        policy.setStatus(PolicyStatus.ACTIVE);

        Policy savedPolicy =
                policyRepository.save(policy);

        CustomerCache customer =
                customerCacheRepository.findById(
                        policy.getCustomerId()
                ).orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer with id "
                                        + policy.getCustomerId()
                                        + " was not found"
                        )
                );

        policyEventPublisher.publishPolicyStatusChanged(
                savedPolicy,
                customer,
                oldStatus
        );

        return policyMapper.toResponse(savedPolicy);
    }

    @Override
    @Transactional
    public PolicyResponse deactivatePolicy(Long id) {

        Policy policy = findPolicyById(id);

        /*
         * Only ACTIVE policies can be deactivated.
         */
        if (policy.getStatus()
                != PolicyStatus.ACTIVE) {

            throw new IllegalStateException(
                    "Only active policies can be deactivated"
            );
        }

        PolicyStatus oldStatus = policy.getStatus();

        policy.setStatus(PolicyStatus.INACTIVE);

        Policy savedPolicy =
                policyRepository.save(policy);

        CustomerCache customer =
                customerCacheRepository.findById(
                        policy.getCustomerId()
                ).orElseThrow(() ->
                        new CustomerNotFoundException(
                                "Customer with id "
                                        + policy.getCustomerId()
                                        + " was not found"
                        )
                );

        policyEventPublisher.publishPolicyStatusChanged(
                savedPolicy,
                customer,
                oldStatus
        );

        return policyMapper.toResponse(savedPolicy);
    }

    @Override
    @Transactional
    public void deletePolicy(Long id) {

        Policy policy = findPolicyById(id);

        policyRepository.delete(policy);
    }

    private Policy findPolicyById(Long id) {

        return policyRepository.findById(id)
                .orElseThrow(() ->
                        new PolicyNotFoundException(
                                "Policy with id "
                                        + id
                                        + " was not found"
                        )
                );
    }

    private void validateDates(
            LocalDate startDate,
            LocalDate endDate
    ) {

        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException(
                    "Start date and end date are required"
            );
        }

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date"
            );
        }
    }
    
    private String generatePolicyNumber() {
        return policyNumberGenerator.generate();
    }
    
}