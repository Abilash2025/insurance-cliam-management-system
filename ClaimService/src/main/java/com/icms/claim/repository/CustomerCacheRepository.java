package com.icms.claim.repository;

import com.icms.claim.entity.CustomerCache;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerCacheRepository
        extends JpaRepository<CustomerCache, Long> {
}