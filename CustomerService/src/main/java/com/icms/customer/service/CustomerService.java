package com.icms.customer.service;

import java.util.List;

import org.springframework.security.core.Authentication;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;

public interface CustomerService {
	
	CustomerResponse createCustomer(
            CreateCustomerRequest request, Authentication authentication);

    CustomerResponse getCustomerById(Long id, Authentication authentication);

    List<CustomerResponse> getAllCustomers();

    CustomerResponse updateCustomer(
            Long id,
            UpdateCustomerRequest request,
            Authentication authentication);

    CustomerResponse activateCustomer(Long id);

    CustomerResponse deactivateCustomer(Long id);

    void deleteCustomer(Long id);
}
