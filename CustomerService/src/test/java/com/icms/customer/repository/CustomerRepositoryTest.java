
package com.icms.customer.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.test.context.ActiveProfiles;

import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;

@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
@ActiveProfiles("test")
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customerRepository.deleteAll();

        customer = new Customer();
        customer.setCustomerNumber("CUST-TEST-001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john.doe.integration@example.com");
        customer.setPhone("9876543210");
        customer.setDateOfBirth(LocalDate.of(1995, 5, 15));
        customer.setAddress("Chennai, Tamil Nadu");
        customer.setStatus(CustomerStatus.ACTIVE);
    }

    @Test
    void shouldSaveAndRetrieveCustomerById() {
        Customer savedCustomer = customerRepository.saveAndFlush(customer);

        Optional<Customer> result =
                customerRepository.findById(savedCustomer.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getCustomerNumber()).isEqualTo("CUST-TEST-001");
        assertThat(result.get().getEmail())
                .isEqualTo("john.doe.integration@example.com");
    }

    @Test
    void shouldFindCustomerByCustomerNumber() {
        customerRepository.saveAndFlush(customer);

        Optional<Customer> result =
                customerRepository.findByCustomerNumber("CUST-TEST-001");

        assertThat(result).isPresent();
        assertThat(result.get().getFirstName()).isEqualTo("John");
        assertThat(result.get().getLastName()).isEqualTo("Doe");
    }

    @Test
    void shouldReturnTrueWhenEmailExists() {
        customerRepository.saveAndFlush(customer);

        boolean exists = customerRepository.existsByEmail(
                "john.doe.integration@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    void shouldReturnFalseWhenEmailDoesNotExist() {
        boolean exists =
                customerRepository.existsByEmail("missing@example.com");

        assertThat(exists).isFalse();
    }

    @Test
    void shouldReturnTrueWhenCustomerNumberExists() {
        customerRepository.saveAndFlush(customer);

        boolean exists =
                customerRepository.existsByCustomerNumber("CUST-TEST-001");

        assertThat(exists).isTrue();
    }

    @Test
    void shouldReturnFalseWhenCustomerNumberDoesNotExist() {
        boolean exists =
                customerRepository.existsByCustomerNumber("CUST-MISSING");

        assertThat(exists).isFalse();
    }

    @Test
    void shouldDeleteCustomerById() {
        Customer savedCustomer = customerRepository.saveAndFlush(customer);

        customerRepository.deleteById(savedCustomer.getId());
        customerRepository.flush();

        assertThat(customerRepository.findById(savedCustomer.getId()))
                .isEmpty();
    }
}

