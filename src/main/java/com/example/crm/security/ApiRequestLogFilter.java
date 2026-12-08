package com.example.crm.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

final class ApiRequestLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(ApiRequestLogFilter.class);
    private static final String FORMAT = "method={} path={} userId={} roles={} status={}";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        int status = HttpStatus.INTERNAL_SERVER_ERROR.value();
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            Object principal = authentication == null ? null : authentication.getPrincipal();
            Long userId = principal instanceof CrmPrincipal crm ? crm.userId() : null;
            Object roles = userId == null ? "-" : authentication.getAuthorities();
            if (status >= 500) {
                log.error(FORMAT, request.getMethod(), request.getRequestURI(), userId, roles, status);
            } else if (status >= 400) {
                log.warn(FORMAT, request.getMethod(), request.getRequestURI(), userId, roles, status);
            } else {
                log.info(FORMAT, request.getMethod(), request.getRequestURI(), userId, roles, status);
            }
        }
    }
}
