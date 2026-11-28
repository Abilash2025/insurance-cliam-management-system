package com.icms.customer.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.icms.customer.entity.Customer;



@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>{
	
	boolean existsByEmail(String email);
	
	Optional<Customer> findByCustomerNumber(String customerNumber);
	
	boolean existsByCustomerNumber(String customerNumber);
	
	
	
	
	
	
}
