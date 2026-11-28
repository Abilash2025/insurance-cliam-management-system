package com.icms.e2e.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class E2eConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream input = E2eConfig.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "application.properties not found in test resources");
            }

            PROPERTIES.load(input);

        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static final String BASE_URL =
            PROPERTIES.getProperty("icms.base-url");

    public static final String MAILPIT_BASE_URL =
            PROPERTIES.getProperty("icms.mailpit.base-url");

    public static final int TIMEOUT_SECONDS =
            Integer.parseInt(PROPERTIES.getProperty("e2e.timeout.seconds"));

    public static final int POLL_INTERVAL_MILLIS =
            Integer.parseInt(PROPERTIES.getProperty("e2e.poll.interval.millis"));

    private E2eConfig() {
    }
}
