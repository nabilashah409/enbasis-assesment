package com.example.app.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Logs every API response with status 4xx or 5xx for failure tracking (e.g. in Loki/Grafana).
 * Runs for all requests so 404s and filter-level failures (e.g. 401) are included.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class ApiFailureLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ApiFailureLoggingFilter.class);

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        StatusCapturingResponseWrapper wrapper = new StatusCapturingResponseWrapper(response);
        filterChain.doFilter(request, wrapper);

        int status = wrapper.getCapturedStatus();
        if (status >= 400 && log.isWarnEnabled()) {
            log.warn("API failure | method={} path={} status={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    status);
        }
    }
}
