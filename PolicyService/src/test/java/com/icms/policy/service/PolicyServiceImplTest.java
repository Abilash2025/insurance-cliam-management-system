package com.icms.policy.service;

import com.icms.policy.dto.request.CreatePolicyRequest;
import com.icms.policy.dto.request.UpdatePolicyRequest;
import com.icms.policy.dto.response.PolicyResponse;
import com.icms.policy.entity.CustomerCache;
import com.icms.policy.entity.Policy;
import com.icms.policy.enums.PolicyStatus;
import com.icms.policy.event.PolicyEventPublisher;
import com.icms.policy.exception.CustomerNotFoundException;
import com.icms.policy.exception.PolicyNotFoundException;
import com.icms.policy.mapper.PolicyMapper;
import com.icms.policy.repository.CustomerCacheRepository;
import com.icms.policy.repository.PolicyRepository;
import com.icms.policy.security.PolicyAuthorizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyServiceImplTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private CustomerCacheRepository customerCacheRepository;

    @Mock
    private PolicyMapper policyMapper;

    @Mock
    private PolicyEventPublisher policyEventPublisher;

    @Mock
    private Authentication authentication;
    
    @Mock
    private PolicyNumberGenerator policyNumberGenerator;
    
    @Mock
    private PolicyAuthorizationService policyAuthorizationService;    
    
    @InjectMocks
    private PolicyServiceImpl policyService;

    private Policy policy;
    private CustomerCache customerCache;

    @BeforeEach
    void setUp() {

        customerCache = new CustomerCache();

        customerCache.setId(1L);
        customerCache.setCustomerNumber("CUS-000001");
        customerCache.setFirstName("John");
        customerCache.setLastName("Doe");
        customerCache.setEmail("john.doe@gmail.com");
        customerCache.setPhone("9876543210");
        customerCache.setAddress("Chennai");

        policy = new Policy();

        policy.setId(1L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("5000.00"));
        policy.setCoverageAmount(new BigDecimal("500000.00"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus(PolicyStatus.ACTIVE);
    }

    // ---------------------------------------------------------
    // CREATE POLICY
    // ---------------------------------------------------------

    @Test
    void shouldCreatePolicySuccessfully() {

        CreatePolicyRequest request = new CreatePolicyRequest(
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        
        when(policyAuthorizationService.canCreatePolicy(
        		anyLong(),
        		any(Authentication.class))
        	).thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customerCache));

        when(policyNumberGenerator.generate())
        .thenReturn("POL-000001");

        when(policyMapper.toEntity(request))
                .thenReturn(policy);

        when(policyRepository.save(any(Policy.class)))
                .thenReturn(policy);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.WAITING_FOR_ACTIVATION,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.createPolicy(request, authentication);

        assertNotNull(result);
        assertEquals("POL-000001", result.policyNumber());
        assertEquals(1L, result.customerId());
        assertEquals("HEALTH", result.policyType());
        assertEquals(PolicyStatus.WAITING_FOR_ACTIVATION, result.status());

        verify(customerCacheRepository, times(1))
                .findById(1L);

        verify(policyRepository, times(1))
                .save(policy);

        verify(policyEventPublisher, times(1))
                .publishPolicyCreated(policy, customerCache);
    }

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExist() {

        CreatePolicyRequest request = new CreatePolicyRequest(
                999L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
        
        when(policyAuthorizationService.canCreatePolicy(
        		anyLong(), 
        		any(Authentication.class))
        	).thenReturn(true);
        
        when(customerCacheRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> policyService.createPolicy(request, authentication)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));

        verify(policyEventPublisher, never())
                .publishPolicyCreated(any(), any());
    }

    @Test
    void shouldThrowExceptionWhenStartDateIsAfterEndDate() {

        CreatePolicyRequest request = new CreatePolicyRequest(
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 1, 1)
        );
        
        when(policyAuthorizationService.canCreatePolicy(
        		anyLong(), 
        		any(Authentication.class))
        	).thenReturn(true);
        
        assertThrows(
                IllegalArgumentException.class,
                () -> policyService.createPolicy(request, authentication)
        );

        verify(customerCacheRepository, never())
                .findById(anyLong());

        verify(policyRepository, never())
                .save(any(Policy.class));
    }

    // ---------------------------------------------------------
    // GET POLICY BY ID
    // ---------------------------------------------------------

    @Test
    void shouldGetPolicyByIdSuccessfully() {

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));
        
        when(policyAuthorizationService.canAccessPolicy(
        		any(Policy.class), 
        		any(Authentication.class))
        	).thenReturn(true);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.getPolicyById(1L,authentication);

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("POL-000001", result.policyNumber());

        verify(policyRepository, times(1))
                .findById(1L);

        verify(policyMapper, times(1))
                .toResponse(policy);
    }

    @Test
    void shouldThrowExceptionWhenPolicyDoesNotExist() {

        when(policyRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyNotFoundException.class,
                () -> policyService.getPolicyById(999L, authentication)
        );

        verify(policyMapper, never())
                .toResponse(any(Policy.class));
    }

    // ---------------------------------------------------------
    // GET ALL POLICIES
    // ---------------------------------------------------------

    @Test
    void shouldGetAllPoliciesSuccessfully() {

        Policy secondPolicy = new Policy();

        secondPolicy.setId(2L);
        secondPolicy.setPolicyNumber("POL-000002");
        secondPolicy.setCustomerId(1L);
        secondPolicy.setPolicyType("LIFE");
        secondPolicy.setPremiumAmount(new BigDecimal("7000.00"));
        secondPolicy.setCoverageAmount(new BigDecimal("1000000.00"));
        secondPolicy.setStartDate(LocalDate.of(2026, 1, 1));
        secondPolicy.setEndDate(LocalDate.of(2026, 12, 31));
        secondPolicy.setStatus(PolicyStatus.ACTIVE);

        when(policyRepository.findAll())
                .thenReturn(List.of(policy, secondPolicy));

        PolicyResponse firstResponse = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        PolicyResponse secondResponse = new PolicyResponse(
                2L,
                "POL-000002",
                1L,
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(firstResponse);

        when(policyMapper.toResponse(secondPolicy))
                .thenReturn(secondResponse);

        List<PolicyResponse> result =
                policyService.getAllPolicies();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("POL-000001", result.get(0).policyNumber());
        assertEquals("POL-000002", result.get(1).policyNumber());

        verify(policyRepository, times(1))
                .findAll();
    }

    // ---------------------------------------------------------
    // UPDATE POLICY
    // ---------------------------------------------------------
    @Test
    void shouldRequestPolicyUpdateSuccessfully() {

        policy.setStatus(PolicyStatus.ACTIVE);

        UpdatePolicyRequest request = new UpdatePolicyRequest(
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));
        
        when(policyAuthorizationService.canRequestUpdate(
        		any(Policy.class), 
        		any(Authentication.class))
        	).thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customerCache));

        when(policyRepository.save(policy))
                .thenReturn(policy);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.UPDATE_REQUESTED,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.requestPolicyUpdate(
                        1L,
                        request,
                        authentication
                );

        assertNotNull(result);

        assertEquals(
                PolicyStatus.UPDATE_REQUESTED,
                policy.getStatus()
        );

        // Actual values must NOT change.
        assertEquals(
                "HEALTH",
                policy.getPolicyType()
        );

        assertEquals(
                new BigDecimal("5000.00"),
                policy.getPremiumAmount()
        );

        assertEquals(
                new BigDecimal("500000.00"),
                policy.getCoverageAmount()
        );

        // Pending values must contain the request.
        assertEquals(
                "LIFE",
                policy.getPendingPolicyType()
        );

        assertEquals(
                new BigDecimal("7000.00"),
                policy.getPendingPremiumAmount()
        );

        assertEquals(
                new BigDecimal("1000000.00"),
                policy.getPendingCoverageAmount()
        );

        assertEquals(
                LocalDate.of(2026, 1, 1),
                policy.getPendingStartDate()
        );

        assertEquals(
                LocalDate.of(2026, 12, 31),
                policy.getPendingEndDate()
        );

        verify(policyRepository)
                .save(policy);

        verify(policyEventPublisher)
                .publishPolicyUpdateRequested(
                        policy,
                        customerCache
                );
    }
    
    @Test
    void shouldThrowExceptionWhenRequestingUpdateForNonExistingPolicy() {

        UpdatePolicyRequest request = new UpdatePolicyRequest(
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );

        when(policyRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyNotFoundException.class,
                () -> policyService.requestPolicyUpdate(
                        999L,
                        request,
                        authentication
                )
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }
    
    @Test
    void shouldNotRequestUpdateForInactivePolicy() {

        policy.setStatus(
                PolicyStatus.INACTIVE
        );

        UpdatePolicyRequest request =
                createUpdatePolicyRequest();

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));
        
        when(policyAuthorizationService.canRequestUpdate(
        		any(Policy.class), 
        		any(Authentication.class))
        	).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> policyService.requestPolicyUpdate(
                        1L,
                        request,
                        authentication
                )
        );

        verify(policyRepository, never())
                .save(any(Policy.class));

        verify(
                policyEventPublisher,
                never()
        ).publishPolicyUpdateRequested(
                any(Policy.class),
                any(CustomerCache.class)
        );
    }
    
    @Test
    void shouldNotRequestAnotherUpdateWhenAlreadyRequested() {

        policy.setStatus(
                PolicyStatus.UPDATE_REQUESTED
        );

        UpdatePolicyRequest request =
                createUpdatePolicyRequest();

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));
        
        when(policyAuthorizationService.canRequestUpdate(
        		any(Policy.class), 
        		any(Authentication.class))
        	).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> policyService.requestPolicyUpdate(
                        1L,
                        request,
                        authentication
                )
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }
    
    @Test
    void shouldApprovePolicyUpdateSuccessfully() {

        policy.setStatus(
                PolicyStatus.UPDATE_REQUESTED
        );

        policy.setPendingPolicyType("LIFE");

        policy.setPendingPremiumAmount(
                new BigDecimal("7000.00")
        );

        policy.setPendingCoverageAmount(
                new BigDecimal("1000000.00")
        );

        policy.setPendingStartDate(
                LocalDate.of(2026, 2, 1)
        );

        policy.setPendingEndDate(
                LocalDate.of(2027, 1, 31)
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customerCache));

        when(policyRepository.save(policy))
                .thenReturn(policy);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2027, 1, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.approvePolicyUpdate(1L);

        assertNotNull(result);

        // Pending values became actual values.
        assertEquals(
                "LIFE",
                policy.getPolicyType()
        );

        assertEquals(
                new BigDecimal("7000.00"),
                policy.getPremiumAmount()
        );

        assertEquals(
                new BigDecimal("1000000.00"),
                policy.getCoverageAmount()
        );

        assertEquals(
                LocalDate.of(2026, 2, 1),
                policy.getStartDate()
        );

        assertEquals(
                LocalDate.of(2027, 1, 31),
                policy.getEndDate()
        );

        // Pending values cleared.
        assertNull(policy.getPendingPolicyType());
        assertNull(policy.getPendingPremiumAmount());
        assertNull(policy.getPendingCoverageAmount());
        assertNull(policy.getPendingStartDate());
        assertNull(policy.getPendingEndDate());

        // Policy becomes active.
        assertEquals(
                PolicyStatus.ACTIVE,
                policy.getStatus()
        );

        verify(policyRepository)
                .save(policy);

        verify(policyEventPublisher)
                .publishPolicyUpdated(
                        policy,
                        customerCache
                );
    }
    
    @Test
    void shouldNotApproveActivePolicy() {

        policy.setStatus(
                PolicyStatus.ACTIVE
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.approvePolicyUpdate(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));

        verify(
                policyEventPublisher,
                never()
        ).publishPolicyUpdated(
                any(Policy.class),
                any(CustomerCache.class)
        );
    }
    
    @Test
    void shouldNotApproveInactivePolicy() {

        policy.setStatus(
                PolicyStatus.INACTIVE
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.approvePolicyUpdate(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }
    // ---------------------------------------------------------
    // ACTIVATE POLICY
    // ---------------------------------------------------------

    @Test
    void shouldActivatePolicyWaitingForActivation() {

        policy.setStatus(
                PolicyStatus.WAITING_FOR_ACTIVATION
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customerCache));

        when(policyRepository.save(policy))
                .thenReturn(policy);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.ACTIVE,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.activatePolicy(1L);

        assertEquals(
                PolicyStatus.ACTIVE,
                result.status()
        );

        assertEquals(
                PolicyStatus.ACTIVE,
                policy.getStatus()
        );

        verify(policyRepository)
                .save(policy);

        verify(policyEventPublisher)
                .publishPolicyStatusChanged(
                        eq(policy),
                        eq(customerCache),
                        eq(PolicyStatus.WAITING_FOR_ACTIVATION)
                );
    }

    @Test
    void shouldNotActivateAlreadyActivePolicy() {

        policy.setStatus(
                PolicyStatus.ACTIVE
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.activatePolicy(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));

        verify(
                policyEventPublisher,
                never()
        ).publishPolicyStatusChanged(
                any(),
                any(),
                any()
        );
    }
    
    @Test
    void shouldNotActivateInactivePolicy() {

        policy.setStatus(
                PolicyStatus.INACTIVE
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.activatePolicy(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }

    // ---------------------------------------------------------
    // DEACTIVATE POLICY
    // ---------------------------------------------------------

    @Test
    void shouldDeactivatePolicySuccessfully() {

        policy.setStatus(PolicyStatus.ACTIVE);

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customerCache));

        when(policyRepository.save(policy))
                .thenReturn(policy);

        PolicyResponse response = new PolicyResponse(
                1L,
                "POL-000001",
                1L,
                "HEALTH",
                new BigDecimal("5000.00"),
                new BigDecimal("500000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31),
                PolicyStatus.INACTIVE,
                null,
                null
        );

        when(policyMapper.toResponse(policy))
                .thenReturn(response);

        PolicyResponse result =
                policyService.deactivatePolicy(1L);

        assertEquals(
                PolicyStatus.INACTIVE,
                result.status()
        );

        assertEquals(
                PolicyStatus.INACTIVE,
                policy.getStatus()
        );

        verify(policyRepository, times(1))
                .save(policy);

        verify(policyEventPublisher, times(1))
                .publishPolicyStatusChanged(
                        eq(policy),
                        eq(customerCache),
                        eq(PolicyStatus.ACTIVE)
                );
    }

    @Test
    void shouldNotDeactivateAlreadyInactivePolicy() {

        policy.setStatus(
                PolicyStatus.INACTIVE
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.deactivatePolicy(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));

        verify(
                policyEventPublisher,
                never()
        ).publishPolicyStatusChanged(
                any(),
                any(),
                any()
        );
    }
    
    @Test
    void shouldNotDeactivatePolicyWaitingForActivation() {

        policy.setStatus(
                PolicyStatus.WAITING_FOR_ACTIVATION
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.deactivatePolicy(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }
    
    @Test
    void shouldNotDeactivatePolicyWithUpdateRequest() {

        policy.setStatus(
                PolicyStatus.UPDATE_REQUESTED
        );

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                IllegalStateException.class,
                () -> policyService.deactivatePolicy(1L)
        );

        verify(policyRepository, never())
                .save(any(Policy.class));
    }
    // ---------------------------------------------------------
    // DELETE POLICY
    // ---------------------------------------------------------

    @Test
    void shouldDeletePolicySuccessfully() {

        when(policyRepository.findById(1L))
                .thenReturn(Optional.of(policy));

        doNothing()
                .when(policyRepository)
                .delete(policy);

        policyService.deletePolicy(1L);

        verify(policyRepository, times(1))
                .findById(1L);

        verify(policyRepository, times(1))
                .delete(policy);
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingPolicy() {

        when(policyRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyNotFoundException.class,
                () -> policyService.deletePolicy(999L)
        );

        verify(policyRepository, never())
                .delete(any(Policy.class));
    }
    
    private UpdatePolicyRequest createUpdatePolicyRequest() {

        return new UpdatePolicyRequest(
                "LIFE",
                new BigDecimal("7000.00"),
                new BigDecimal("1000000.00"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)
        );
    }
}