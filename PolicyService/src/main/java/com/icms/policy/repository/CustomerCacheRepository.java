package com.icms.policy.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.icms.policy.entity.CustomerCache;

public interface CustomerCacheRepository
extends JpaRepository<CustomerCache, Long> {
}
