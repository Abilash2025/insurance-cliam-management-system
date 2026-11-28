package com.icms.customer.mapper;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.entity.Customer;

@Component
public class CustomerMapper {

    public Customer toEntity(CreateCustomerRequest request) {

        Customer customer = new Customer();

       BeanUtils.copyProperties(request, customer);

        return customer;
    }

    public void updateEntity(
            Customer customer,
            UpdateCustomerRequest request) {

        BeanUtils.copyProperties(request, customer);

    }

    public CustomerResponse toResponse(Customer customer) {

        CustomerResponse response = new CustomerResponse();

        BeanUtils.copyProperties(customer, response);

        return response;
    }
}
