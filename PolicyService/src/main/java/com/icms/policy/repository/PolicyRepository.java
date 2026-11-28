package com.icms.policy.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.icms.policy.entity.Policy;

public interface PolicyRepository extends JpaRepository<Policy, Long>{

	boolean existsByPolicyNumber(String policyNumber);

    boolean existsByCustomerId(Long customerId);

    List<Policy> findByCustomerId(Long customerId);
}
