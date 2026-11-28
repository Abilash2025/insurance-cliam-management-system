package com.icms.customer.mapper;

import com.icms.customer.dto.request.CreateCustomerRequest;
import com.icms.customer.dto.request.UpdateCustomerRequest;
import com.icms.customer.dto.response.CustomerResponse;
import com.icms.customer.entity.Customer;
import com.icms.customer.enums.CustomerStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerMapperTest {

    private CustomerMapper customerMapper;

    @BeforeEach
    void setUp() {
        customerMapper = new CustomerMapper();
    }

    @Test
    void toEntity_shouldMapCreateRequestCorrectly() {

        CreateCustomerRequest request = new CreateCustomerRequest(
                "John",
                "Doe",
                "john.doe@example.com",
                "9876543210",
                LocalDate.of(1995, 5, 10),
                "Chennai"
        );

        Customer customer = customerMapper.toEntity(request);

        assertThat(customer).isNotNull();
        assertThat(customer.getFirstName()).isEqualTo("John");
        assertThat(customer.getLastName()).isEqualTo("Doe");
        assertThat(customer.getEmail())
                .isEqualTo("john.doe@example.com");
        assertThat(customer.getPhone())
                .isEqualTo("9876543210");
        assertThat(customer.getDateOfBirth())
                .isEqualTo(LocalDate.of(1995, 5, 10));
        assertThat(customer.getAddress())
                .isEqualTo("Chennai");
    }

    @Test
    void updateEntity_shouldUpdateCustomerFields() {

        Customer customer = new Customer();

        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john.doe@example.com");
        customer.setPhone("9876543210");
        customer.setDateOfBirth(LocalDate.of(1995, 5, 10));
        customer.setAddress("Chennai");

        UpdateCustomerRequest request = new UpdateCustomerRequest(
                "Jane",
                "Smith",
                "jane.smith@example.com",
                "9876543211",
                LocalDate.of(1996, 6, 15),
                "Bangalore"
        );

        customerMapper.updateEntity(customer, request);

        assertThat(customer.getFirstName()).isEqualTo("Jane");
        assertThat(customer.getLastName()).isEqualTo("Smith");
        assertThat(customer.getEmail())
                .isEqualTo("jane.smith@example.com");
        assertThat(customer.getPhone())
                .isEqualTo("9876543211");
        assertThat(customer.getDateOfBirth())
                .isEqualTo(LocalDate.of(1996, 6, 15));
        assertThat(customer.getAddress())
                .isEqualTo("Bangalore");
    }

    @Test
    void toResponse_shouldMapCustomerCorrectly() {

        Customer customer = new Customer();

        customer.setId(1L);
        customer.setCustomerNumber("CUS-000001");
        customer.setFirstName("John");
        customer.setLastName("Doe");
        customer.setEmail("john.doe@example.com");
        customer.setPhone("9876543210");
        customer.setDateOfBirth(LocalDate.of(1995, 5, 10));
        customer.setAddress("Chennai");
        customer.setStatus(CustomerStatus.ACTIVE);

        CustomerResponse response = customerMapper.toResponse(customer);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getCustomerNumber())
                .isEqualTo("CUS-000001");
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Doe");
        assertThat(response.getEmail())
                .isEqualTo("john.doe@example.com");
        assertThat(response.getPhone())
                .isEqualTo("9876543210");
        assertThat(response.getDateOfBirth())
                .isEqualTo(LocalDate.of(1995, 5, 10));
        assertThat(response.getAddress()).isEqualTo("Chennai");
        assertThat(response.getStatus())
                .isEqualTo(CustomerStatus.ACTIVE);
    }
}