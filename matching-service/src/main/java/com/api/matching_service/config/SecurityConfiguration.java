package com.api.matching_service.config;

import com.api.matching_service.dto.ApiResponse;
import com.api.matching_service.security.MatchingJwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfiguration {
    @Bean SecurityFilterChain security(HttpSecurity http, MatchingJwtAuthenticationFilter filter, ObjectMapper mapper) throws Exception {
        return http.csrf(c -> c.disable()).httpBasic(c -> c.disable()).formLogin(c -> c.disable())
                .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(c -> c.authenticationEntryPoint((req,res,ex) -> {
                    res.setStatus(HttpStatus.UNAUTHORIZED.value()); res.setContentType("application/json");
                    mapper.writeValue(res.getOutputStream(), ApiResponse.error("Unauthorized", 401));
                }))
                .authorizeHttpRequests(c -> c.requestMatchers("/actuator/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll().anyRequest().authenticated())
                .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class).build();
    }
}
