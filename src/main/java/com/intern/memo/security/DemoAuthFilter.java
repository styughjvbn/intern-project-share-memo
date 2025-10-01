package com.intern.memo.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

public class DemoAuthFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String jwt = request.getHeader("X-Demo-JWT");

        long userNo = 1L;   // 기본값
        long officeNo = 100L;

        if (jwt != null && !jwt.isBlank()) {
            try {
                // JWT는 "header.payload.signature" 구조
                String[] parts = jwt.split("\\.");
                if (parts.length >= 2) {
                    String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
                    Map<String, Object> payload = objectMapper.readValue(payloadJson, Map.class);

                    if (payload.containsKey("auth")) {
                        Map<String, Object> auth = (Map<String, Object>) payload.get("auth");

                        if (auth.get("u") != null) {
                            userNo = Long.parseLong(auth.get("u").toString());
                        }
                        if (auth.get("o") != null) {
                            officeNo = Long.parseLong(auth.get("o").toString());
                        }
                    }
                }
            } catch (Exception e) {
                logger.warn("Failed to parse X-Demo-JWT, using defaults", e);
            }
        }

        SecurityUser principal = new SecurityUser(userNo, officeNo, "demo-user");

        AbstractAuthenticationToken authToken = new AbstractAuthenticationToken(java.util.List.of()) {
            @Override public Object getCredentials() { return ""; }
            @Override public Object getPrincipal() { return principal; }
        };
        authToken.setAuthenticated(true);

        SecurityContextHolder.getContext().setAuthentication(authToken);

        filterChain.doFilter(request, response);
    }
}
