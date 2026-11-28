package com.icms.customer.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class CustomerNumberGenerator {

    private final JdbcTemplate jdbcTemplate;

    public CustomerNumberGenerator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String generate() {

        Long nextId = jdbcTemplate.queryForObject(
                "SELECT nextval('customer_number_seq')",
                Long.class
        );

        return String.format("CUS-%06d", nextId);
    }
}