package com.icms.claim.repository;

import com.icms.claim.entity.PolicyCache;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyCacheRepository
        extends JpaRepository<PolicyCache, Long> {
}