package com.icms.auth.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.icms.auth.entity.Role;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

    	System.out.println("========== JWT FILTER ==========");
    	System.out.println("Request URI: " + request.getRequestURI());
    	System.out.println("Servlet Path: " + request.getServletPath());
    	System.out.println("Context Path: " + request.getContextPath());
    	System.out.println("Method: " + request.getMethod());
    	System.out.println("Authorization: " + request.getHeader("Authorization"));
    	System.out.println("================================");
    	
    	
        String authorizationHeader =
                request.getHeader(HttpHeaders.AUTHORIZATION);

        // No Bearer token: let Spring Security handle the request.
        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7).trim();

        if (token.isEmpty()) {
            writeUnauthorizedResponse(response);
            return;
        }

        try {
            if (!jwtService.isTokenValid(token)) {
                writeUnauthorizedResponse(response);
                return;
            }

            String userId = jwtService.extractUserId(token);
            String roleClaim = jwtService.extractRole(token);

            if (userId == null || roleClaim == null) {
                writeUnauthorizedResponse(response);
                return;
            }

            Role role = Role.valueOf(roleClaim);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            userId,
                            null,
                            List.of(
                                    new SimpleGrantedAuthority(
                                            "ROLE_" + role.name()
                                    )
                            )
                    );

            SecurityContextHolder.getContext()
                    .setAuthentication(authentication);

        } catch (JwtException
                | IllegalArgumentException exception) {

            SecurityContextHolder.clearContext();
            writeUnauthorizedResponse(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorizedResponse(
            HttpServletResponse response
    ) throws IOException {

        SecurityContextHolder.clearContext();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"error\":\"Unauthorized\",\"message\":\"Invalid or expired bearer token\"}"
        );
    }
}