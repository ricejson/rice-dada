package com.rice.dada.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URI;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SameOriginFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!java.util.Set.of("GET", "HEAD", "OPTIONS").contains(request.getMethod())) {
            String origin = request.getHeader("Origin");
            if (origin != null && !sameHost(origin, request.getHeader("Host"))) {
                response.setStatus(403);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":40300,\"data\":null,\"message\":\"禁止跨站写操作\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean sameHost(String origin, String host) {
        try {
            URI originUri = URI.create(origin);
            return ("http".equals(originUri.getScheme()) || "https".equals(originUri.getScheme()))
                    && originUri.getRawAuthority().equalsIgnoreCase(host);
        } catch (Exception exception) {
            return false;
        }
    }
}
