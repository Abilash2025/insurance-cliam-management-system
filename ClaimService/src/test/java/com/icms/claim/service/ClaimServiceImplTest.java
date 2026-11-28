package com.icms.claim.service;

import com.icms.claim.dto.request.CreateClaimRequest;
import com.icms.claim.dto.request.UpdateClaimRequest;
import com.icms.claim.dto.response.ClaimResponse;
import com.icms.claim.entity.Claim;
import com.icms.claim.enums.ClaimStatus;
import com.icms.claim.entity.CustomerCache;
import com.icms.claim.entity.PolicyCache;
import com.icms.claim.event.ClaimEventPublisher;
import com.icms.claim.exception.AccessDeniedException;
import com.icms.claim.exception.ClaimNotFoundException;
import com.icms.claim.exception.CustomerNotFoundException;
import com.icms.claim.exception.InvalidClaimException;
import com.icms.claim.exception.PolicyNotFoundException;
import com.icms.claim.mapper.ClaimMapper;
import com.icms.claim.repository.ClaimRepository;
import com.icms.claim.repository.CustomerCacheRepository;
import com.icms.claim.repository.PolicyCacheRepository;
import com.icms.claim.security.ClaimAuthorizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimServiceImplTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private CustomerCacheRepository customerCacheRepository;

    @Mock
    private PolicyCacheRepository policyCacheRepository;

    @Mock
    private ClaimMapper claimMapper;

    @Mock
    private ClaimEventPublisher claimEventPublisher;
    
    @Mock
    private ClaimAuthorizationService claimAuthorizationService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private ClaimServiceImpl claimService;

    private CustomerCache customer;
    private PolicyCache policy;
    private Claim claim;

    @BeforeEach
    void setUp() {

        customer = new CustomerCache();
        customer.setId(1L);
        customer.setCustomerNumber("CUS-000001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john@example.com");
        customer.setPhone("9876543210");

        policy = new PolicyCache();
        policy.setId(10L);
        policy.setPolicyNumber("POL-000001");
        policy.setCustomerId(1L);
        policy.setPolicyType("HEALTH");
        policy.setPremiumAmount(new BigDecimal("10000"));
        policy.setCoverageAmount(new BigDecimal("500000"));
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setStatus("ACTIVE");

        claim = new Claim();
        claim.setId(100L);
        claim.setClaimNumber("CLM-000001");
        claim.setCustomerId(1L);
        claim.setPolicyId(10L);
        claim.setClaimType("MEDICAL");
        claim.setClaimAmount(new BigDecimal("100000"));
        claim.setDescription("Hospitalization");
        claim.setIncidentDate(LocalDate.of(2026, 6, 15));
        claim.setStatus(ClaimStatus.SUBMITTED);
    }


    // ============================================================
    // CREATE CLAIM
    // ============================================================

    @Test
    void shouldCreateClaimSuccessfully() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );
        
        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        when(claimRepository.count())
                .thenReturn(0L);

        when(claimMapper.toEntity(request))
                .thenReturn(claim);

        when(claimRepository.save(claim))
                .thenReturn(claim);

        ClaimResponse response = mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.createClaim(request, authentication);

        assertSame(response, result);

        assertEquals(
                "CLM-000001",
                claim.getClaimNumber()
        );

        assertEquals(
                ClaimStatus.SUBMITTED,
                claim.getStatus()
        );

        verify(customerCacheRepository)
                .findById(1L);

        verify(policyCacheRepository)
                .findById(10L);

        verify(claimRepository)
                .save(claim);

        verify(claimEventPublisher)
                .publishClaimCreated(
                        claim,
                        customer,
                        policy
                );
    }


    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExist() {

        CreateClaimRequest request = new CreateClaimRequest(
                999L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(999L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(policyCacheRepository, never())
                .findById(anyLong());

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenPolicyDoesNotExist() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                999L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyNotFoundException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenPolicyBelongsToAnotherCustomer() {

        policy.setCustomerId(2L);

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );
        
        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenPolicyIsInactive() {

        policy.setStatus("INACTIVE");

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenIncidentDateIsBeforePolicyStartDate() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2025, 12, 31)
        );

        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenIncidentDateIsAfterPolicyEndDate() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2027, 1, 1)
        );

        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenClaimAmountExceedsCoverage() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("600000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(1L, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.createClaim(request, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldDenyCustomerWhenCreatingClaimForAnotherCustomer() {

        CreateClaimRequest request = new CreateClaimRequest(
                2L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(
                2L,
                authentication
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.createClaim(
                        request,
                        authentication
                )
        );

        verify(claimAuthorizationService)
                .canCreateForCustomer(
                        2L,
                        authentication
                );

        verifyNoInteractions(customerCacheRepository);
        verifyNoInteractions(policyCacheRepository);
        verifyNoInteractions(claimRepository);
        verifyNoInteractions(claimMapper);
        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldAllowAdminToCreateClaimForAnotherCustomer() {

        CreateClaimRequest request = new CreateClaimRequest(
                2L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(
                2L,
                authentication
        )).thenReturn(true);

        CustomerCache anotherCustomer = new CustomerCache();
        anotherCustomer.setId(2L);
        anotherCustomer.setCustomerNumber("CUS-000002");
        anotherCustomer.setFirstName("Jane");
        anotherCustomer.setLastName("Doe");
        anotherCustomer.setEmail("jane@example.com");
        anotherCustomer.setPhone("9876543211");

        PolicyCache anotherPolicy = new PolicyCache();
        anotherPolicy.setId(10L);
        anotherPolicy.setPolicyNumber("POL-000002");
        anotherPolicy.setCustomerId(2L);
        anotherPolicy.setPolicyType("HEALTH");
        anotherPolicy.setPremiumAmount(new BigDecimal("10000"));
        anotherPolicy.setCoverageAmount(new BigDecimal("500000"));
        anotherPolicy.setStartDate(LocalDate.of(2026, 1, 1));
        anotherPolicy.setEndDate(LocalDate.of(2026, 12, 31));
        anotherPolicy.setStatus("ACTIVE");

        Claim anotherClaim = new Claim();
        anotherClaim.setId(101L);
        anotherClaim.setCustomerId(2L);
        anotherClaim.setPolicyId(10L);

        when(customerCacheRepository.findById(2L))
                .thenReturn(Optional.of(anotherCustomer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(anotherPolicy));

        when(claimRepository.count())
                .thenReturn(1L);

        when(claimMapper.toEntity(request))
                .thenReturn(anotherClaim);

        when(claimRepository.save(anotherClaim))
                .thenReturn(anotherClaim);

        ClaimResponse response = mock(ClaimResponse.class);

        when(claimMapper.toResponse(anotherClaim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.createClaim(
                        request,
                        authentication
                );

        assertSame(response, result);

        verify(claimAuthorizationService)
                .canCreateForCustomer(
                        2L,
                        authentication
                );

        verify(claimRepository)
                .save(anotherClaim);

        verify(claimEventPublisher)
                .publishClaimCreated(
                        anotherClaim,
                        anotherCustomer,
                        anotherPolicy
                );
    }
    
    @Test
    void shouldDenyClaimsOfficerFromCreatingClaim() {

        CreateClaimRequest request = new CreateClaimRequest(
                1L,
                10L,
                "MEDICAL",
                new BigDecimal("100000"),
                "Hospitalization",
                LocalDate.of(2026, 6, 15)
        );

        when(claimAuthorizationService.canCreateForCustomer(
                1L,
                authentication
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.createClaim(
                        request,
                        authentication
                )
        );

        verify(claimAuthorizationService)
                .canCreateForCustomer(
                        1L,
                        authentication
                );

        verifyNoInteractions(customerCacheRepository);
        verifyNoInteractions(policyCacheRepository);
        verifyNoInteractions(claimRepository);
        verifyNoInteractions(claimMapper);
        verifyNoInteractions(claimEventPublisher);
    }
    // ============================================================
    // GET CLAIM
    // ============================================================

    @Test
    void shouldGetClaimByIdSuccessfully() {

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);
        
        ClaimResponse response = mock(ClaimResponse.class);
        
        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.getClaimById(100L, authentication);

        assertSame(response, result);

        verify(claimRepository)
                .findById(100L);

        verify(claimMapper)
                .toResponse(claim);
    }


    @Test
    void shouldThrowExceptionWhenClaimDoesNotExist() {

        when(claimRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.getClaimById(999L, authentication)
        );

        verify(claimMapper, never())
                .toResponse(any());

    }
    
    @Test
    void shouldThrowAccessDeniedExceptionWhenGettingClaimWithoutAccess() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.getClaimById(100L, authentication)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimMapper);
    }

    // ============================================================
    // GET ALL
    // ============================================================

    @Test
    void shouldGetAllClaimsSuccessfully() {

        Claim secondClaim = new Claim();
        secondClaim.setId(101L);

        when(claimRepository.findAll())
                .thenReturn(List.of(
                        claim,
                        secondClaim
                ));

        ClaimResponse firstResponse =
                mock(ClaimResponse.class);

        ClaimResponse secondResponse =
                mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(firstResponse);

        when(claimMapper.toResponse(secondClaim))
                .thenReturn(secondResponse);

        List<ClaimResponse> result =
                claimService.getAllClaims();

        assertEquals(2, result.size());

        assertSame(
                firstResponse,
                result.get(0)
        );

        assertSame(
                secondResponse,
                result.get(1)
        );

        verify(claimRepository)
                .findAll();
    }
    
    @Test
    void shouldReturnEmptyListWhenNoClaimsExist() {
        when(claimRepository.findAll()).thenReturn(Collections.emptyList());

        List<ClaimResponse> result = claimService.getAllClaims();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(claimRepository).findAll();
        verifyNoInteractions(claimMapper);
    }


    // ============================================================
    // UPDATE
    // ============================================================

    @Test
    void shouldUpdateClaimSuccessfully() {

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated hospitalization details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        when(claimRepository.save(claim))
                .thenReturn(claim);

        ClaimResponse response =
                mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.updateClaim(
                        100L,
                        request,
                        authentication
                );

        assertSame(response, result);

        verify(claimMapper)
                .updateEntity(
                        claim,
                        request
                );

        verify(claimRepository)
                .save(claim);

        verify(claimEventPublisher)
                .publishClaimUpdated(
                        claim,
                        customer,
                        policy
                );
    }


    @Test
    void shouldThrowExceptionWhenUpdatingNonSubmittedClaim() {

        claim.setStatus(
                ClaimStatus.UNDER_REVIEW
        );

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.updateClaim(
                        100L,
                        request,
                        authentication
                )
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenUpdatingWithInactivePolicy() {

        policy.setStatus("INACTIVE");

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.updateClaim(
                        100L,
                        request,
                        authentication
                )
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenUpdatedIncidentDateIsOutsidePolicyPeriod() {

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated details",
                LocalDate.of(2027, 1, 1)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.updateClaim(
                        100L,
                        request,
                        authentication
                )
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }


    @Test
    void shouldThrowExceptionWhenUpdatedClaimAmountExceedsCoverage() {

        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("600000"),
                "Updated details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);
        
        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.updateClaim(
                        100L,
                        request,
                        authentication
                )
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }
    
    @Test
    void shouldThrowAccessDeniedExceptionWhenUpdatingClaimWithoutAccess() {
        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated claim details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.updateClaim(100L, request, authentication)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
        verifyNoInteractions(customerCacheRepository);
        verifyNoInteractions(policyCacheRepository);
        verifyNoInteractions(claimMapper);
    }
    
    @Test
    void shouldThrowClaimNotFoundExceptionWhenUpdatingNonexistentClaim() {
        UpdateClaimRequest request = new UpdateClaimRequest(
                "MEDICAL",
                new BigDecimal("120000"),
                "Updated claim details",
                LocalDate.of(2026, 6, 20)
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.updateClaim(100L, request, authentication)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldThrowCustomerNotFoundExceptionWhenUpdatingClaimWithMissingCustomer() {
        when(claimRepository.findById(100L)).thenReturn(Optional.of(claim));
        when(claimAuthorizationService.canAccess(claim, authentication)).thenReturn(true);
        when(customerCacheRepository.findById(claim.getCustomerId()))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> claimService.updateClaim(
                        100L,
                        new UpdateClaimRequest(
                                "MEDICAL",
                                new BigDecimal("120000"),
                                "Updated claim details",
                                LocalDate.of(2026, 6, 20)
                        ),
                        authentication
                )
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    
    @Test
    void shouldThrowPolicyNotFoundExceptionWhenUpdatingClaimWithMissingPolicy() {
        when(claimRepository.findById(100L)).thenReturn(Optional.of(claim));
        when(claimAuthorizationService.canAccess(claim, authentication)).thenReturn(true);
        when(customerCacheRepository.findById(claim.getCustomerId()))
                .thenReturn(Optional.of(customer));
        when(policyCacheRepository.findById(claim.getPolicyId()))
                .thenReturn(Optional.empty());

        assertThrows(
                PolicyNotFoundException.class,
                () -> claimService.updateClaim(
                        100L,
                        new UpdateClaimRequest(
                                "MEDICAL",
                                new BigDecimal("120000"),
                                "Updated claim details",
                                LocalDate.of(2026, 6, 20)
                        ),
                        authentication
                )
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
        // ============================================================
    // SUBMIT FOR REVIEW
    // ============================================================

    @Test
    void shouldSubmitClaimForReviewSuccessfully() {

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);
        
        when(claimRepository.save(claim))
                .thenReturn(claim);

        ClaimResponse response =
                mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        ClaimResponse result =
                claimService.submitForReview(100L, authentication);

        assertSame(response, result);

        assertEquals(
                ClaimStatus.UNDER_REVIEW,
                claim.getStatus()
        );

        verify(claimRepository)
                .save(claim);

        verify(claimEventPublisher)
                .publishClaimStatusChanged(
                        claim,
                        customer,
                        policy,
                        "SUBMITTED"
                );
    }


    @Test
    void shouldNotSubmitClaimForReviewWhenNotSubmitted() {

        claim.setStatus(
                ClaimStatus.UNDER_REVIEW
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.submitForReview(100L, authentication)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldThrowAccessDeniedExceptionWhenSubmittingClaimWithoutAccess() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.submitForReview(100L, authentication)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    
    @Test
    void shouldThrowClaimNotFoundExceptionWhenSubmittingNonexistentClaim() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.submitForReview(100L, authentication)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    // ============================================================
    // APPROVE
    // ============================================================

    @Test
    void shouldApproveClaimSuccessfully() {

        claim.setStatus(
                ClaimStatus.UNDER_REVIEW
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimRepository.save(claim))
                .thenReturn(claim);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        ClaimResponse response =
                mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.approveClaim(100L);

        assertSame(response, result);

        assertEquals(
                ClaimStatus.APPROVED,
                claim.getStatus()
        );

        verify(claimEventPublisher)
                .publishClaimStatusChanged(
                        claim,
                        customer,
                        policy,
                        "UNDER_REVIEW"
                );
    }


    @Test
    void shouldNotApproveSubmittedClaim() {

        claim.setStatus(
                ClaimStatus.SUBMITTED
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.approveClaim(100L)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldThrowClaimNotFoundExceptionWhenApprovingNonexistentClaim() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.approveClaim(100L)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }

    // ============================================================
    // REJECT
    // ============================================================

    @Test
    void shouldRejectClaimSuccessfully() {

        claim.setStatus(
                ClaimStatus.UNDER_REVIEW
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimRepository.save(claim))
                .thenReturn(claim);

        when(customerCacheRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(policyCacheRepository.findById(10L))
                .thenReturn(Optional.of(policy));

        ClaimResponse response =
                mock(ClaimResponse.class);

        when(claimMapper.toResponse(claim))
                .thenReturn(response);

        ClaimResponse result =
                claimService.rejectClaim(100L);

        assertSame(response, result);

        assertEquals(
                ClaimStatus.REJECTED,
                claim.getStatus()
        );

        verify(claimEventPublisher)
                .publishClaimStatusChanged(
                        claim,
                        customer,
                        policy,
                        "UNDER_REVIEW"
                );
    }


    @Test
    void shouldNotRejectSubmittedClaim() {

        claim.setStatus(
                ClaimStatus.SUBMITTED
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.rejectClaim(100L)
        );

        verify(claimRepository, never())
                .save(any());

        verifyNoInteractions(claimEventPublisher);
    }

    @Test
    void shouldThrowInvalidClaimExceptionWhenRejectingNonexistentClaim() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.rejectClaim(100L)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    
    @Test
    void shouldThrowIllegalStateExceptionWhenRejectingApprovedClaim() {
        claim.setStatus(ClaimStatus.APPROVED);

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.rejectClaim(100L)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    
    @Test
    void shouldThrowInvalidClaimExceptionWhenRejectingAlreadyRejectedClaim() {
        claim.setStatus(ClaimStatus.REJECTED);

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        assertThrows(
        		InvalidClaimException.class,
                () -> claimService.rejectClaim(100L)
        );

        verify(claimRepository, never()).save(any());
        verifyNoInteractions(claimEventPublisher);
    }
    // ============================================================
    // DELETE
    // ============================================================

    @Test
    void shouldDeleteClaimSuccessfully() {

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        claimService.deleteClaim(100L, authentication);

        verify(claimRepository)
                .delete(claim);
    }


    @Test
    void shouldNotDeleteApprovedClaim() {

        claim.setStatus(
                ClaimStatus.APPROVED
        );

        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));
        
        when(claimAuthorizationService.canAccess(claim, authentication))
        .thenReturn(true);

        assertThrows(
                InvalidClaimException.class,
                () -> claimService.deleteClaim(100L, authentication)
        );

        verify(claimRepository, never())
                .delete(any());
    }


    @Test
    void shouldThrowExceptionWhenDeletingNonExistingClaim() {

        when(claimRepository.findById(999L))
                .thenReturn(Optional.empty());
        
        assertThrows(
                ClaimNotFoundException.class,
                () -> claimService.deleteClaim(999L, authentication)
        );

        verify(claimRepository, never())
                .delete(any());
    }
    
    @Test
    void shouldThrowAccessDeniedExceptionWhenDeletingClaimWithoutAccess() {
        when(claimRepository.findById(100L))
                .thenReturn(Optional.of(claim));

        when(claimAuthorizationService.canAccess(claim, authentication))
                .thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> claimService.deleteClaim(100L, authentication)
        );

        verify(claimRepository, never()).delete(any());
        verify(claimRepository, never()).save(any());
    }
}