package com.icms.notification.config;

import org.slf4j.MDC;

public class CorrelationIdUtil {

	private CorrelationIdUtil() {
	}

	public static String getCorrelationId() {
		return MDC.get(CorrelationIdFilter.CORRELATION_ID_MDC_KEY);
	}
}
