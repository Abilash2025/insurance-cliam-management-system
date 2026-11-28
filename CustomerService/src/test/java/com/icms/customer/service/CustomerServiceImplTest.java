package com.icms.customer.service;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;
import com.icms.customer.event.CustomerEventPublisher;
import com.icms.customer.exception.AccessDeniedException;
import com.icms.customer.exception.CustomerNotFoundException;
import com.icms.customer.exception.DuplicateCustomerException;
import com.icms.customer.mapper.CustomerMapper;
import com.icms.customer.repository.CustomerRepository;
import com.icms.customer.security.CustomerAuthorizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.security.core.Authentication;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private CustomerEventPublisher customerEventPublisher;

    @Mock
    private CustomerNumberGenerator customerNumberGenerator;

    @Mock
    private CustomerAuthorizationService customerAuthorizationService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private Customer customer;

    private CustomerResponse customerResponse;

    private CreateCustomerRequest createRequest;

    private UpdateCustomerRequest updateRequest;

    @BeforeEach
    void setUp() {

        customer = new Customer();

        customer.setId(100L);
        customer.setCustomerNumber("CUS-000001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john@example.com");
        customer.setPhone("9876543210");
        customer.setDateOfBirth(
                LocalDate.of(2000, 5, 15)
        );
        customer.setAddress("Chennai");
        customer.setStatus(CustomerStatus.ACTIVE);

        customerResponse = mock(CustomerResponse.class);

        createRequest = new CreateCustomerRequest(
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai"
        );

        updateRequest = new UpdateCustomerRequest(
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai"
        );
    }

    // ============================================================
    // CREATE CUSTOMER
    // ============================================================

    @Test
    void shouldCreateCustomerWhenCustomerCreatesOwnProfile() {

        when(customerAuthorizationService.canCreateCustomer(
                eq("john@example.com"),
                eq(authentication)
        )).thenReturn(true);

        when(customerRepository.existsByEmail(
                "john@example.com"
        )).thenReturn(false);

        when(customerMapper.toEntity(createRequest))
                .thenReturn(customer);

        when(customerNumberGenerator.generate())
                .thenReturn("CUS-000001");

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.createCustomer(
                        createRequest,
                        authentication
                );

        assertSame(customerResponse, result);

        assertEquals(
                "CUS-000001",
                customer.getCustomerNumber()
        );

        assertEquals(
                CustomerStatus.ACTIVE,
                customer.getStatus()
        );

        verify(customerAuthorizationService)
                .canCreateCustomer(
                        "john@example.com",
                        authentication
                );

        verify(customerRepository)
                .existsByEmail("john@example.com");

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerCreated(customer);

        verify(customerMapper)
                .toResponse(customer);
    }

    @Test
    void shouldAllowAdminToCreateCustomer() {

        when(customerAuthorizationService.canCreateCustomer(
                eq("john@example.com"),
                eq(authentication)
        )).thenReturn(true);

        when(customerRepository.existsByEmail(
                "john@example.com"
        )).thenReturn(false);

        when(customerMapper.toEntity(createRequest))
                .thenReturn(customer);

        when(customerNumberGenerator.generate())
                .thenReturn("CUS-000001");

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.createCustomer(
                        createRequest,
                        authentication
                );

        assertSame(customerResponse, result);

        verify(customerAuthorizationService)
                .canCreateCustomer(
                        "john@example.com",
                        authentication
                );

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerCreated(customer);
    }

    @Test
    void shouldRejectUnauthorizedCustomerCreation() {

        when(customerAuthorizationService.canCreateCustomer(
                eq("john@example.com"),
                eq(authentication)
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> customerService.createCustomer(
                        createRequest,
                        authentication
                )
        );

        verify(customerAuthorizationService)
                .canCreateCustomer(
                        "john@example.com",
                        authentication
                );

        verifyNoInteractions(
                customerRepository,
                customerMapper,
                customerEventPublisher,
                customerNumberGenerator
        );
    }

    @Test
    void shouldRejectDuplicateCustomerEmail() {

        when(customerAuthorizationService.canCreateCustomer(
                eq("john@example.com"),
                eq(authentication)
        )).thenReturn(true);

        when(customerRepository.existsByEmail(
                "john@example.com"
        )).thenReturn(true);

        assertThrows(
                DuplicateCustomerException.class,
                () -> customerService.createCustomer(
                        createRequest,
                        authentication
                )
        );

        verify(customerRepository)
                .existsByEmail("john@example.com");

        verify(customerMapper, never())
                .toEntity(any());

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher,
                customerNumberGenerator
        );
    }

    // ============================================================
    // GET CUSTOMER BY ID
    // ============================================================

    @Test
    void shouldGetOwnCustomerProfile() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(true);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.getCustomerById(
                        100L,
                        authentication
                );

        assertSame(customerResponse, result);

        verify(customerRepository)
                .findById(100L);

        verify(customerAuthorizationService)
                .canAccessCustomer(
                        100L,
                        authentication
                );

        verify(customerMapper)
                .toResponse(customer);
    }

    @Test
    void shouldAllowAdminToGetAnyCustomer() {

        when(customerRepository.findById(200L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(true);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.getCustomerById(
                        200L,
                        authentication
                );

        assertSame(customerResponse, result);

        verify(customerAuthorizationService)
                .canAccessCustomer(
                        100L,
                        authentication
                );
    }

    @Test
    void shouldRejectCustomerAccessingAnotherProfile() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> customerService.getCustomerById(
                        100L,
                        authentication
                )
        );

        verify(customerRepository)
                .findById(100L);

        verify(customerAuthorizationService)
                .canAccessCustomer(
                        100L,
                        authentication
                );

        verify(customerMapper, never())
                .toResponse(any());
    }

    @Test
    void shouldThrowWhenCustomerDoesNotExist() {

        when(customerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.getCustomerById(
                        999L,
                        authentication
                )
        );

        verify(customerRepository)
                .findById(999L);

        verifyNoInteractions(
                customerAuthorizationService,
                customerMapper
        );
    }

    // ============================================================
    // GET ALL CUSTOMERS
    // ============================================================

    @Test
    void shouldGetAllCustomers() {

        Customer customer2 = new Customer();

        customer2.setId(101L);
        customer2.setCustomerNumber("CUS-000002");
        customer2.setFirstName("Jane");
        customer2.setLastName("Doe");
        customer2.setEmail("jane@example.com");
        customer2.setStatus(CustomerStatus.ACTIVE);

        CustomerResponse response2 =
                mock(CustomerResponse.class);

        when(customerRepository.findAll())
                .thenReturn(List.of(
                        customer,
                        customer2
                ));

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        when(customerMapper.toResponse(customer2))
                .thenReturn(response2);

        List<CustomerResponse> result =
                customerService.getAllCustomers();

        assertEquals(2, result.size());

        assertSame(
                customerResponse,
                result.get(0)
        );

        assertSame(
                response2,
                result.get(1)
        );

        verify(customerRepository)
                .findAll();

        verify(customerMapper)
                .toResponse(customer);

        verify(customerMapper)
                .toResponse(customer2);
    }

    // ============================================================
    // UPDATE CUSTOMER
    // ============================================================

    @Test
    void shouldUpdateOwnCustomerProfile() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(true);

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.updateCustomer(
                        100L,
                        updateRequest,
                        authentication
                );

        assertSame(customerResponse, result);

        verify(customerRepository)
                .findById(100L);

        verify(customerAuthorizationService)
                .canAccessCustomer(
                        100L,
                        authentication
                );

        verify(customerMapper)
                .updateEntity(
                        customer,
                        updateRequest
                );

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerUpdated(customer);
    }

    @Test
    void shouldUpdateCustomerWithoutChangingEmail() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(true);

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.updateCustomer(
                        100L,
                        updateRequest,
                        authentication
                );

        assertSame(customerResponse, result);

        verify(customerRepository, never())
                .existsByEmail(anyString());

        verify(customerMapper)
                .updateEntity(
                        customer,
                        updateRequest
                );

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerUpdated(customer);
    }

    @Test
    void shouldRejectCustomerUpdatingAnotherProfile() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(false);

        assertThrows(
                AccessDeniedException.class,
                () -> customerService.updateCustomer(
                        100L,
                        updateRequest,
                        authentication
                )
        );

        verify(customerRepository)
                .findById(100L);

        verify(customerAuthorizationService)
                .canAccessCustomer(
                        100L,
                        authentication
                );

        verify(customerMapper, never())
                .updateEntity(any(), any());

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher
        );
    }

    @Test
    void shouldRejectDuplicateEmailDuringUpdate() {

        customer.setEmail("old@example.com");

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerAuthorizationService.canAccessCustomer(
                100L,
                authentication
        )).thenReturn(true);

        when(customerRepository.existsByEmail(
                "john@example.com"
        )).thenReturn(true);

        assertThrows(
                DuplicateCustomerException.class,
                () -> customerService.updateCustomer(
                        100L,
                        updateRequest,
                        authentication
                )
        );

        verify(customerRepository)
                .existsByEmail("john@example.com");

        verify(customerMapper, never())
                .updateEntity(any(), any());

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher
        );
    }

    @Test
    void shouldThrowWhenUpdatingNonExistingCustomer() {

        when(customerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.updateCustomer(
                        999L,
                        updateRequest,
                        authentication
                )
        );

        verify(customerRepository)
                .findById(999L);

        verifyNoInteractions(
                customerAuthorizationService,
                customerMapper
        );
    }

    // ============================================================
    // ACTIVATE CUSTOMER
    // ============================================================

    @Test
    void shouldActivateInactiveCustomer() {

        customer.setStatus(CustomerStatus.INACTIVE);

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.activateCustomer(100L);

        assertSame(customerResponse, result);

        assertEquals(
                CustomerStatus.ACTIVE,
                customer.getStatus()
        );

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerStatusChanged(
                        customer,
                        CustomerStatus.INACTIVE
                );
    }

    @Test
    void shouldThrowWhenActivatingNonExistingCustomer() {

        when(customerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.activateCustomer(999L)
        );

        verify(customerRepository)
                .findById(999L);

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher,
                customerMapper
        );
    }

    @Test
    void shouldReturnExistingCustomerWhenAlreadyActive() {

        customer.setStatus(CustomerStatus.ACTIVE);

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.activateCustomer(100L);

        assertSame(customerResponse, result);

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher
        );
    }

    // ============================================================
    // DEACTIVATE CUSTOMER
    // ============================================================

    @Test
    void shouldDeactivateActiveCustomer() {

        customer.setStatus(CustomerStatus.ACTIVE);

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.save(customer))
                .thenReturn(customer);

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.deactivateCustomer(100L);

        assertSame(customerResponse, result);

        assertEquals(
                CustomerStatus.INACTIVE,
                customer.getStatus()
        );

        verify(customerRepository)
                .save(customer);

        verify(customerEventPublisher)
                .publishCustomerStatusChanged(
                        customer,
                        CustomerStatus.ACTIVE
                );
    }

    @Test
    void shouldThrowWhenDeactivatingNonExistingCustomer() {

        when(customerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.deactivateCustomer(999L)
        );

        verify(customerRepository)
                .findById(999L);

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher,
                customerMapper
        );
    }

    @Test
    void shouldReturnExistingCustomerWhenAlreadyInactive() {

        customer.setStatus(CustomerStatus.INACTIVE);

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        when(customerMapper.toResponse(customer))
                .thenReturn(customerResponse);

        CustomerResponse result =
                customerService.deactivateCustomer(100L);

        assertSame(customerResponse, result);

        verify(customerRepository, never())
                .save(any());

        verifyNoInteractions(
                customerEventPublisher
        );
    }

    // ============================================================
    // DELETE CUSTOMER
    // ============================================================

    @Test
    void shouldDeleteCustomer() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        customerService.deleteCustomer(100L);

        verify(customerRepository)
                .findById(100L);

        verify(customerRepository)
                .delete(customer);
    }

    @Test
    void shouldPropagateRepositoryFailureWhenDeletingCustomer() {

        when(customerRepository.findById(100L))
                .thenReturn(Optional.of(customer));

        doThrow(new RuntimeException("Database deletion failed"))
                .when(customerRepository)
                .delete(customer);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> customerService.deleteCustomer(100L)
        );

        assertEquals(
                "Database deletion failed",
                exception.getMessage()
        );

        verify(customerRepository)
                .findById(100L);

        verify(customerRepository)
                .delete(customer);
    }

    @Test
    void shouldThrowWhenDeletingNonExistingCustomer() {

        when(customerRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.deleteCustomer(999L)
        );

        verify(customerRepository)
                .findById(999L);

        verify(customerRepository, never())
                .delete(any());
    }
}