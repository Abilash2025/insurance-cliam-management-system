package com.icms.customer.service;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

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

import jakarta.transaction.Transactional;

@Service
public class CustomerServiceImpl implements CustomerService {

	private final CustomerRepository customerRepository;
	private final CustomerMapper customerMapper;
	private final CustomerEventPublisher customerEventPublisher;
	private final CustomerNumberGenerator customerNumberGenerator;
	private final CustomerAuthorizationService customerAuthorizationService;

	public CustomerServiceImpl(
	        CustomerRepository customerRepository,
	        CustomerMapper customerMapper,
	        CustomerEventPublisher customerEventPublisher,
	        CustomerNumberGenerator customerNumberGenerator,
	        CustomerAuthorizationService customerAuthorizationService
	) {
	    this.customerRepository = customerRepository;
	    this.customerMapper = customerMapper;
	    this.customerEventPublisher = customerEventPublisher;
	    this.customerNumberGenerator = customerNumberGenerator;
	    this.customerAuthorizationService = customerAuthorizationService;
	}

	@Override
	@Transactional
	public CustomerResponse createCustomer(CreateCustomerRequest request, Authentication authentication) {

		if (!customerAuthorizationService.canCreateCustomer(
	            request.getEmail(),
	            authentication)) {
			
	        throw new AccessDeniedException(
	                "You are not authorized to create this customer profile"
	        );
	    }
		
		String email = request.getEmail()
	            .trim()
	            .toLowerCase();
		
		if (customerRepository.existsByEmail(email)) {

			throw new DuplicateCustomerException("Customer with email " + email + " already exists");
		}
		
		request.setEmail(email);
		
		Customer customer = customerMapper.toEntity(request);

		customer.setCustomerNumber(generateCustomerNumber());

		customer.setStatus(CustomerStatus.ACTIVE);

		Customer savedCustomer = customerRepository.save(customer);

		customerEventPublisher.publishCustomerCreated(savedCustomer);

		return customerMapper.toResponse(savedCustomer);
	}

	@Override
	public CustomerResponse getCustomerById(Long id, Authentication authentication) {
		
		Customer customer = findCustomerById(id);
		
		if(!customerAuthorizationService.canAccessCustomer(customer.getId(), authentication)) {
			throw new AccessDeniedException(
		            "You are not authorized to access this customer"
				    );
		}
		return customerMapper.toResponse(customer);
	}

	@PreAuthorize("hasRole('ADMIN')")
	@Override
	public List<CustomerResponse> getAllCustomers() {

		return customerRepository.findAll().stream().map(customerMapper::toResponse).toList();
	}

	@Override
	public CustomerResponse updateCustomer(Long id, UpdateCustomerRequest request, Authentication authentication) {

		Customer customer = findCustomerById(id);
		
		if (!customerAuthorizationService.canAccessCustomer(
		        customer.getId(),
		        authentication
		)) {
		    throw new AccessDeniedException(
		            "You are not authorized to update this customer"
		    );
		}

		if (!customer.getEmail().equalsIgnoreCase(request.getEmail())
				&& customerRepository.existsByEmail(request.getEmail())) {

			throw new DuplicateCustomerException("Customer with email " + request.getEmail() + " already exists");
		}

		customerMapper.updateEntity(customer, request);

		Customer updatedCustomer = customerRepository.save(customer);

		customerEventPublisher.publishCustomerUpdated(updatedCustomer);

		return customerMapper.toResponse(updatedCustomer);
	}

	@Override
	public CustomerResponse activateCustomer(Long id) {

		Customer customer = findCustomerById(id);

		if (customer.getStatus() == CustomerStatus.ACTIVE) {

			return customerMapper.toResponse(customer);
		}

		CustomerStatus oldStatus = customer.getStatus();

		customer.setStatus(CustomerStatus.ACTIVE);

		Customer updatedCustomer = customerRepository.save(customer);

		customerEventPublisher.publishCustomerStatusChanged(updatedCustomer, oldStatus);

		return customerMapper.toResponse(updatedCustomer);
	}

	@Override
	public CustomerResponse deactivateCustomer(Long id) {

		Customer customer = findCustomerById(id);

		if (customer.getStatus() == CustomerStatus.INACTIVE) {

			return customerMapper.toResponse(customer);
		}

		CustomerStatus oldStatus = customer.getStatus();

		customer.setStatus(CustomerStatus.INACTIVE);

		Customer updatedCustomer = customerRepository.save(customer);

		customerEventPublisher.publishCustomerStatusChanged(
				updatedCustomer, oldStatus);
		
		return customerMapper.toResponse(updatedCustomer);
	}

	@Override
	public void deleteCustomer(Long id) {

		Customer customer = findCustomerById(id);

		customerRepository.delete(customer);
	}

	private Customer findCustomerById(Long id) {

		return customerRepository.findById(id)
				.orElseThrow(() -> new CustomerNotFoundException("Customer with id " + id + " was not found"));
	}

	private String generateCustomerNumber() {

		return customerNumberGenerator.generate();
	}

}
