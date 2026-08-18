package com.example.apigateway.config;

import com.example.apigateway.filter.AuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final AuthenticationFilter authenticationFilter;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Public routes first (no authentication)
                .route("auth_register", r -> r
                        .path("/api/auth/register")
                        .uri("http://user-service:8081"))
                .route("auth_login", r -> r
                        .path("/api/auth/login")
                        .uri("http://user-service:8081"))

                // Then protected routes
                .route("user_service", r -> r
                        .path("/api/users/**")
                        .filters(f -> f.filter(authenticationFilter))
                        .uri("http://user-service:8081"))
                .route("account_service", r -> r
                        .path("/api/accounts/**")
                        .filters(f -> f.filter(authenticationFilter))
                        .uri("http://account-service:8082"))
                .route("transaction_service", r -> r
                        .path("/api/transactions/**")
                        .filters(f -> f.filter(authenticationFilter))
                        .uri("http://transaction-service:8083"))
                .build();
    }
}



