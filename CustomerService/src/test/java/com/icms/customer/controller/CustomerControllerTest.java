package com.icms.customer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.enums.CustomerStatus;
import com.icms.customer.exception.CustomerNotFoundException;
import com.icms.customer.service.CustomerService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(CustomerController.class)
@ActiveProfiles("test")
@Import(CustomerControllerTest.TestMethodSecurityConfig.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CustomerService customerService;


    // ============================================================
    // TEST SECURITY CONFIGURATION
    // ============================================================

    @TestConfiguration(proxyBeanMethods = false)
    @EnableMethodSecurity
    static class TestMethodSecurityConfig {
    }


    // ============================================================
    // CREATE
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldCreateCustomer() throws Exception {

        CreateCustomerRequest request = new CreateCustomerRequest(
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai"
        );

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.createCustomer(
                any(CreateCustomerRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/customers")
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Customer created successfully"))
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.customerNumber")
                        .value("CUS-000001"))
                .andExpect(jsonPath("$.data.firstName").value("John"))
                .andExpect(jsonPath("$.data.lastName").value("Doe"))
                .andExpect(jsonPath("$.data.email")
                        .value("john@example.com"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(customerService).createCustomer(
                any(CreateCustomerRequest.class),
                any()
        );
    }


    // ============================================================
    // CREATE - ADMIN
    // ============================================================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldAllowAdminToCreateCustomer() throws Exception {

        CreateCustomerRequest request = new CreateCustomerRequest(
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai"
        );

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.createCustomer(
                any(CreateCustomerRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                        post("/api/customers")
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(100));

        verify(customerService).createCustomer(
                any(CreateCustomerRequest.class),
                any()
        );
    }


    // ============================================================
    // CREATE - VALIDATION
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldRejectInvalidCreateRequest() throws Exception {

        CreateCustomerRequest request = new CreateCustomerRequest(
                "",
                "",
                "invalid-email",
                "123",
                LocalDate.now().plusDays(1),
                ""
        );

        mockMvc.perform(
                        post("/api/customers")
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(customerService);
    }


    // ============================================================
    // GET BY ID
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldGetCustomerById() throws Exception {

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.getCustomerById(
                eq(100L),
                any()
        )).thenReturn(response);

        mockMvc.perform(get("/api/customers/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Customer retrieved successfully"))
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.customerNumber")
                        .value("CUS-000001"))
                .andExpect(jsonPath("$.data.email")
                        .value("john@example.com"));

        verify(customerService).getCustomerById(
                eq(100L),
                any()
        );
    }


    // ============================================================
    // GET ALL
    // ============================================================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldGetAllCustomers() throws Exception {

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.getAllCustomers())
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].customerNumber")
                        .value("CUS-000001"))
                .andExpect(jsonPath("$.data[0].email")
                        .value("john@example.com"));

        verify(customerService).getAllCustomers();
    }


    // ============================================================
    // UPDATE
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldUpdateCustomer() throws Exception {

        UpdateCustomerRequest request = new UpdateCustomerRequest(
                "John",
                "Doe Updated",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Bangalore"
        );

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe Updated",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Bangalore",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.updateCustomer(
                eq(100L),
                any(UpdateCustomerRequest.class),
                any()
        )).thenReturn(response);

        mockMvc.perform(
                        patch("/api/customers/100")
                                .contentType(APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Customer updated successfully"))
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.lastName")
                        .value("Doe Updated"))
                .andExpect(jsonPath("$.data.address")
                        .value("Bangalore"));

        verify(customerService).updateCustomer(
                eq(100L),
                any(UpdateCustomerRequest.class),
                any()
        );
    }


    // ============================================================
    // ACTIVATE
    // ============================================================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldActivateCustomer() throws Exception {

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.activateCustomer(100L))
                .thenReturn(response);

        mockMvc.perform(patch("/api/customers/100/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Customer activated successfully"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(customerService).activateCustomer(100L);
    }


    // ============================================================
    // DEACTIVATE
    // ============================================================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldDeactivateCustomer() throws Exception {

        CustomerResponse response = new CustomerResponse(
                100L,
                "CUS-000001",
                "John",
                "Doe",
                "john@example.com",
                "9876543210",
                LocalDate.of(2000, 5, 15),
                "Chennai",
                CustomerStatus.INACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        when(customerService.deactivateCustomer(100L))
                .thenReturn(response);

        mockMvc.perform(patch("/api/customers/100/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Customer deactivated successfully"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        verify(customerService).deactivateCustomer(100L);
    }


    // ============================================================
    // DELETE
    // ============================================================

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void shouldDeleteCustomer() throws Exception {

        doNothing().when(customerService).deleteCustomer(100L);

        mockMvc.perform(delete("/api/customers/100"))
                .andExpect(status().isNoContent());

        verify(customerService).deleteCustomer(100L);
    }


    // ============================================================
    // NOT FOUND
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldReturnNotFoundWhenCustomerDoesNotExist()
            throws Exception {

        when(customerService.getCustomerById(
                eq(999L),
                any()
        )).thenThrow(
                new CustomerNotFoundException(
                        "Customer with id 999 was not found"
                )
        );

        mockMvc.perform(get("/api/customers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Customer with id 999 was not found"));

        verify(customerService).getCustomerById(
                eq(999L),
                any()
        );
    }


    // ============================================================
    // AUTHORIZATION - GET ALL
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldForbidCustomerFromGettingAllCustomers() throws Exception {

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isForbidden());

        verify(customerService, never()).getAllCustomers();
    }


    @Test
    @WithMockUser(
            username = "claims-officer",
            roles = "CLAIMS_OFFICER"
    )
    void shouldForbidClaimsOfficerFromGettingAllCustomers()
            throws Exception {

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isForbidden());

        verify(customerService, never()).getAllCustomers();
    }


    // ============================================================
    // AUTHORIZATION - ACTIVATE
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldForbidCustomerFromActivatingCustomer() throws Exception {

        mockMvc.perform(patch("/api/customers/100/activate"))
                .andExpect(status().isForbidden());

        verify(customerService, never()).activateCustomer(anyLong());
    }


    // ============================================================
    // AUTHORIZATION - DEACTIVATE
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldForbidCustomerFromDeactivatingCustomer()
            throws Exception {

        mockMvc.perform(patch("/api/customers/100/deactivate"))
                .andExpect(status().isForbidden());

        verify(customerService, never()).deactivateCustomer(anyLong());
    }


    // ============================================================
    // AUTHORIZATION - DELETE
    // ============================================================

    @Test
    @WithMockUser(username = "customer", roles = "CUSTOMER")
    void shouldForbidCustomerFromDeletingCustomer() throws Exception {

        mockMvc.perform(delete("/api/customers/100"))
                .andExpect(status().isForbidden());

        verify(customerService, never()).deleteCustomer(anyLong());
    }
}