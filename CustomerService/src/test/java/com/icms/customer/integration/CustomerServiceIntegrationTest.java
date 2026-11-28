package com.icms.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;
import com.icms.customer.event.CustomerEventPublisher;
import com.icms.customer.exception.DuplicateCustomerException;
import com.icms.customer.repository.CustomerRepository;
import com.icms.customer.security.CustomerAuthorizationService;
import com.icms.customer.service.CustomerService;
import com.icms.customer.service.CustomerNumberGenerator;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CustomerServiceIntegrationTest {

	@Autowired
	private CustomerService customerService;
	
	@Autowired
	private CustomerRepository customerRepository;
	
	@MockitoBean
	private CustomerEventPublisher customerEventPublisher;
	
	@MockitoBean
	private CustomerAuthorizationService customerAuthorizationService;
	
	private final Authentication authentication = mock(Authentication.class);
	
	private CreateCustomerRequest createRequest(String email) {
	    return new CreateCustomerRequest(
	            "John",
	            "Doe",
	            email,
	            "9876543210",
	            LocalDate.of(1995, 5, 15),
	            "Chennai, Tamil Nadu");
	}
	
	private UpdateCustomerRequest updateRequest(String email) {
	    return new UpdateCustomerRequest(
	            "John",
	            "Updated",
	            email,
	            "9876543211",
	            LocalDate.of(1995, 5, 15),
	            "Bengaluru, Karnataka");
	}
	
	@Test
	void shouldCreateCustomerAndPersistIt() {
	    String email = "create.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(email, authentication))
	            .thenReturn(true);
	
	    CustomerResponse response =
	            customerService.createCustomer(createRequest(email), authentication);
	
	    assertThat(response).isNotNull();
	    assertThat(response.getId()).isNotNull();
	    assertThat(response.getCustomerNumber()).startsWith("CUS-");
	    assertThat(response.getEmail()).isEqualTo(email);
	
	    Customer savedCustomer = customerRepository.findById(response.getId())
	            .orElseThrow();
	
	    assertThat(savedCustomer.getFirstName()).isEqualTo("John");
	    assertThat(savedCustomer.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
	}
	
	@Test
	void shouldRetrieveCustomerById() {
	    String email = "retrieve.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(email, authentication))
	            .thenReturn(true);
	
	    CustomerResponse created =
	            customerService.createCustomer(createRequest(email), authentication);
	
	    when(customerAuthorizationService.canAccessCustomer(
	            created.getId(), authentication))
	            .thenReturn(true);
	
	    CustomerResponse retrieved =
	            customerService.getCustomerById(created.getId(), authentication);
	
	    assertThat(retrieved.getId()).isEqualTo(created.getId());
	    assertThat(retrieved.getEmail()).isEqualTo(email);
	}
	
	@Test
	void shouldUpdateCustomerAndPersistChanges() {
	    String originalEmail = "update.integration@example.com";
	    String updatedEmail = "updated.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(originalEmail, authentication))
	            .thenReturn(true);
	
	    CustomerResponse created = customerService.createCustomer(
	            createRequest(originalEmail), authentication);
	
	    when(customerAuthorizationService.canAccessCustomer(
	            created.getId(), authentication))
	            .thenReturn(true);
	
	    CustomerResponse updated = customerService.updateCustomer(
	            created.getId(), updateRequest(updatedEmail), authentication);
	
	    assertThat(updated.getEmail()).isEqualTo(updatedEmail);
	    assertThat(updated.getLastName()).isEqualTo("Updated");
	
	    Customer persisted = customerRepository.findById(created.getId())
	            .orElseThrow();
	
	    assertThat(persisted.getEmail()).isEqualTo(updatedEmail);
	    assertThat(persisted.getAddress()).isEqualTo("Bengaluru, Karnataka");
	}
	
	@Test
	void shouldRejectDuplicateEmail() {
	    String email = "duplicate.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(email, authentication))
	            .thenReturn(true);
	
	    customerService.createCustomer(createRequest(email), authentication);
	
	    assertThatThrownBy(() ->
	            customerService.createCustomer(createRequest(email), authentication))
	            .isInstanceOf(DuplicateCustomerException.class);
	}
	
	@Test
	void shouldDeactivateAndReactivateCustomer() {
	    String email = "status.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(email, authentication))
	            .thenReturn(true);
	
	    CustomerResponse created =
	            customerService.createCustomer(createRequest(email), authentication);
	
	    CustomerResponse deactivated =
	            customerService.deactivateCustomer(created.getId());
	
	    assertThat(deactivated.getStatus()).isEqualTo(CustomerStatus.INACTIVE);
	
	    CustomerResponse activated =
	            customerService.activateCustomer(created.getId());
	
	    assertThat(activated.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
	
	    Customer persisted = customerRepository.findById(created.getId())
	            .orElseThrow();
	
	    assertThat(persisted.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
	}
	
	@Test
	void shouldDeleteCustomerFromDatabase() {
	    String email = "delete.integration@example.com";
	
	    when(customerAuthorizationService.canCreateCustomer(email, authentication))
	            .thenReturn(true);
	
	    CustomerResponse created =
	            customerService.createCustomer(createRequest(email), authentication);
	
	    customerService.deleteCustomer(created.getId());
	
	    assertThat(customerRepository.findById(created.getId())).isEmpty();
	}


}
