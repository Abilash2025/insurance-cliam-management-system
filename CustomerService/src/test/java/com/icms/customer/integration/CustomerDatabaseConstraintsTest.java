package com.icms.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;
import com.icms.customer.repository.CustomerRepository;

import jakarta.persistence.EntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@ActiveProfiles("test")
class CustomerDatabaseConstraintsTest {
	
	
	@Autowired
	private CustomerRepository customerRepository;
	
	@Autowired
	private EntityManager entityManager;
	
	private Customer createCustomer(
	        String customerNumber,
	        String email) {
	
	    Customer customer = new Customer();
	    customer.setCustomerNumber(customerNumber);
	    customer.setFirstName("John");
	    customer.setLastName("Doe");
	    customer.setEmail(email);
	    customer.setPhone("9876543210");
	    customer.setDateOfBirth(LocalDate.of(1995, 5, 15));
	    customer.setAddress("Chennai, Tamil Nadu");
	    customer.setStatus(CustomerStatus.ACTIVE);
	
	    return customer;
	}
	
	@BeforeEach
	void cleanPersistenceContext() {
	    entityManager.clear();
	}
	
	@Test
	void shouldPersistCustomerWithValidData() {
	    Customer customer = createCustomer(
	            "CUS-CONSTRAINT-001",
	            "constraint.valid@example.com");
	
	    Customer savedCustomer = customerRepository.saveAndFlush(customer);
	
	    assertThat(savedCustomer.getId()).isNotNull();
	    assertThat(customerRepository.findById(savedCustomer.getId()))
	            .isPresent();
	}
	
	@Test
	void shouldRejectDuplicateCustomerNumber() {
	    Customer firstCustomer = createCustomer(
	            "CUS-DUPLICATE-001",
	            "constraint.first@example.com");
	
	    customerRepository.saveAndFlush(firstCustomer);
	
	    Customer duplicateCustomer = createCustomer(
	            "CUS-DUPLICATE-001",
	            "constraint.second@example.com");
	
	    assertThatThrownBy(
	            () -> customerRepository.saveAndFlush(duplicateCustomer))
	            .isInstanceOf(DataIntegrityViolationException.class);
	}
	
	@Test
	void shouldRejectDuplicateEmail() {
	    Customer firstCustomer = createCustomer(
	            "CUS-EMAIL-001",
	            "constraint.duplicate@example.com");
	
	    customerRepository.saveAndFlush(firstCustomer);
	
	    Customer duplicateCustomer = createCustomer(
	            "CUS-EMAIL-002",
	            "constraint.duplicate@example.com");
	
	    assertThatThrownBy(
	            () -> customerRepository.saveAndFlush(duplicateCustomer))
	            .isInstanceOf(DataIntegrityViolationException.class);
	}
	
	@Test
	void shouldRejectNullCustomerNumber() {
	    Customer customer = createCustomer(
	            null,
	            "constraint.nullnumber@example.com");
	
	    assertThatThrownBy(
	            () -> customerRepository.saveAndFlush(customer))
	            .isInstanceOf(DataIntegrityViolationException.class);
	}
	
	@Test
	void shouldRejectNullEmail() {
	    Customer customer = createCustomer(
	            "CUS-NULL-EMAIL",
	            null);
	
	    assertThatThrownBy(
	            () -> customerRepository.saveAndFlush(customer))
	            .isInstanceOf(DataIntegrityViolationException.class);
	}


}
