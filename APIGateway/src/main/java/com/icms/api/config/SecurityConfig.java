package com.icms.api.config;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

	@Value("${jwt.secret}")
	private String jwtSecret;

	@Bean
	ReactiveJwtDecoder jwtDecoder() {

	    SecretKey secretKey = Keys.hmacShaKeyFor(
	            jwtSecret.getBytes(StandardCharsets.UTF_8)
	    );

	    return NimbusReactiveJwtDecoder
	            .withSecretKey(secretKey)
	            .macAlgorithm(MacAlgorithm.HS256)
	            .build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {

	    CorsConfiguration configuration = new CorsConfiguration();

	    configuration.setAllowedOrigins(
	            List.of("http://localhost:5173")
	    );

	    configuration.setAllowedMethods(
	            Arrays.asList(
	                    "GET",
	                    "POST",
	                    "PUT",
	                    "PATCH",
	                    "DELETE",
	                    "OPTIONS"
	            )
	    );

	    configuration.setAllowedHeaders(
	            List.of("*")
	    );

	    configuration.setAllowCredentials(true);

	    UrlBasedCorsConfigurationSource source =
	            new UrlBasedCorsConfigurationSource();

	    source.registerCorsConfiguration("/**", configuration);

	    return source;
	}
	@Bean
	SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {

	    return http
	            .csrf(ServerHttpSecurity.CsrfSpec::disable)

	            .cors(cors ->
	            cors.configurationSource(corsConfigurationSource())
	    )
	            .authorizeExchange(exchange -> exchange

	                    // Public endpoints
	                    .pathMatchers(
	                            "/api/auth/register",
	                            "/api/auth/login",
	                            "/api/auth/csrf",
	                            "/api/auth/refresh",
	                            "/api/auth/logout"
	                    ).permitAll()

	                    .pathMatchers("/actuator/**").permitAll()

	                    // Admin-only endpoints
	                    .pathMatchers("/api/admin/users/**")
	                    .hasRole("ADMIN")

	                    // All other endpoints require authentication
	                    .anyExchange().authenticated()
	            )

	            .oauth2ResourceServer(oauth2 ->
	                    oauth2.jwt(jwt ->
	                            jwt.jwtAuthenticationConverter(
	                                    jwtAuthenticationConverter()
	                            )
	                    )
	            )
	            .build();
	}

	@Bean
	Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {

		return jwt -> {

			String role = jwt.getClaimAsString("role");

			var authorities = role == null ? Collections.<org.springframework.security.core.GrantedAuthority>emptyList()
					: Collections.singletonList(
							new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + role));

			return Mono.just(new JwtAuthenticationToken(jwt, authorities));
		};
	}
}