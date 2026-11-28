package com.icms.policy.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class PolicyNumberGenerator {

    private final JdbcTemplate jdbcTemplate;

    public PolicyNumberGenerator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String generate() {

        Long sequenceValue = jdbcTemplate.queryForObject(
                "SELECT nextval('policy_number_seq')",
                Long.class
        );

        return String.format(
                "POL-%06d",
                sequenceValue
        );
    }
}