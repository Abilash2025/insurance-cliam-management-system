package com.icms.policy.config;

import org.slf4j.MDC;

public final class CorrelationIdUtil {

    private static final String CORRELATION_ID =
            "correlationId";

    private CorrelationIdUtil() {
    }

    public static String getCorrelationId() {

        return MDC.get(CORRELATION_ID);
    }
}