package com.api.matching_service.security;

import com.api.matching_service.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class MatchingJwtAuthenticationFilter extends OncePerRequestFilter {
    private final MatchingJwtService jwt;
    private final ObjectMapper mapper;
    public MatchingJwtAuthenticationFilter(MatchingJwtService jwt, ObjectMapper mapper) { this.jwt = jwt; this.mapper = mapper; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                String subject = jwt.subject(header.substring(7).trim());
                if (subject == null || subject.isBlank()) { unauthorized(response); return; }
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(subject, null,
                        AuthorityUtils.createAuthorityList("ROLE_USER")));
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext(); unauthorized(response); return;
            }
        }
        chain.doFilter(request, response);
    }
    private void unauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(401); response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), ApiResponse.error("Unauthorized", 401));
    }
}
