package com.icms.customer.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.ApiResponse;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.service.CustomerService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

	private final CustomerService customerService;

    public CustomerController(
            CustomerService customerService) {

        this.customerService = customerService;
    }
    
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<CustomerResponse>>
    createCustomer(
            @Valid
            @RequestBody
            CreateCustomerRequest request,
            Authentication authentication) {

        CustomerResponse response =
                customerService.createCustomer(request, authentication);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Customer created successfully",
                                response
                        )
                );
    }
    
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>>
    getCustomerById(
            @PathVariable Long id,
            Authentication authentication) {

        CustomerResponse response =
                customerService.getCustomerById(id, authentication);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer retrieved successfully",
                        response
                )
        );
    }
    
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerResponse>>>
    getAllCustomers() {

        List<CustomerResponse> response =
                customerService.getAllCustomers();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customers retrieved successfully",
                        response
                )
        );
    }
    
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>>
    updateCustomer(
            @PathVariable Long id,
            @Valid
            @RequestBody
            UpdateCustomerRequest request,
            Authentication authentication) {

        CustomerResponse response =
                customerService.updateCustomer(
                        id,
                        request,
                        authentication
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer updated successfully",
                        response
                )
        );
    }
    
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<CustomerResponse>>
    activateCustomer(
            @PathVariable Long id) {

        CustomerResponse response =
                customerService.activateCustomer(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer activated successfully",
                        response
                )
        );
    }
    
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<CustomerResponse>>
    deactivateCustomer(
            @PathVariable Long id) {

        CustomerResponse response =
                customerService.deactivateCustomer(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Customer deactivated successfully",
                        response
                )
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCustomer(
            @PathVariable Long id) {

        customerService.deleteCustomer(id);

        return ResponseEntity.noContent().build();
    }


    
}
