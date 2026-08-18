package com.example.apigateway.filter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthenticationFilter implements GatewayFilter {

    private final JwtService jwtService;

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Skip authentication for auth endpoints
        if (path.startsWith("/api/auth")) {
            return chain.filter(exchange);
        }

        if (!request.getHeaders().containsKey(AUTHORIZATION_HEADER)) {
            log.warn("Missing Authorization header for path: {}", path);
            return handleUnauthorized(exchange, "Missing Authorization header");
        }

        String authHeader = request.getHeaders().getFirst(AUTHORIZATION_HEADER);

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            log.warn("Invalid Authorization header format for path: {}", path);
            return handleUnauthorized(exchange, "Invalid Authorization header format. Expected: Bearer <token>");
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        try {
            if (!jwtService.isTokenValid(token)) {
                log.warn("Invalid JWT Token for path: {}", path);
                return handleUnauthorized(exchange, "Invalid or expired JWT token");
            }

            String email = jwtService.extractEmail(token);
            Long userId = jwtService.extractUserId(token);
            String role = jwtService.extractRole(token);

            log.info("Authenticated user: email={}, userId={}, role={}, path={}", email, userId, role, path);

            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-User-Id", userId.toString())
                    .header("X-User-Email", email)
                    .header("X-User-Role", role)
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(mutatedRequest)
                    .build();

            return chain.filter(mutatedExchange);

        } catch (Exception e) {
            log.error("Error validating JWT token: {}", e.getMessage());
            return handleUnauthorized(exchange, "Error validating JWT token: " + e.getMessage());
        }
    }

    private Mono<Void> handleUnauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String json = String.format(
                "{\"success\":false,\"message\":\"%s\",\"data\":null,\"timestamp\":\"%s\"}",
                message,
                LocalDateTime.now()
        );

        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}

/**
 *
 * req for : localhost:8080/api/users/2
 *
 * [ag] localhost:8080/api/users/2
 * GatewayConfig : localhost:8080/api/users/2 (protected)
 * now filter
 *
 * [request] check for Authorization header (ok)
 * value -> startsWith Bearer (ok)
 * substring to get token (ok)
 *
 * extract from token: email(subject) , userId(claims) , role(claims)
 *
 * [request] make shallow copy
 * now we change the req, we attach the following fields into header
 *  .header("X-User-Id", userId.toString())
 *  .header("X-User-Email", email)
 *  .header("X-User-Role", role)
 *
 *  and now this mutated request gets forwarded to the downstream microservices
 *
 *
 *                                                      api-gateway
 *                                                      |     |   |
 *                                                  ----           -------
 *                                     user-service   account-service
 *                                                                       transaction service
 */