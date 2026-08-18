package com.example.apigateway.router;

import com.example.apigateway.handler.AuthHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
@RequiredArgsConstructor
public class AuthRouter {

    // Handler class containing the business logic
    private final AuthHandler authHandler;
    /*
     * We only have handlers for the routes where the gateway itself needs to do some work.
     * For the other routes, the gateway simply forwards the request after authentication.
     */

    @Bean
    public RouterFunction<ServerResponse> authRoutes() {

        /*
         * RouterFunction maps HTTP requests to handler methods.
         *
         * Similar Spring MVC Controller:
         *
         * @PostMapping("/api/auth/register")
         * public ResponseEntity<?> register() { ... }
         *
         * Instead of @PostMapping, WebFlux Functional Routing
         * explicitly maps URLs to handler methods.
         */

        return route(
                // If a POST request comes to /api/auth/register
                POST("/api/auth/register"),

                // Call authHandler.register(request)
                authHandler::register
        )

                // If a POST request comes to /api/auth/login
                .andRoute(
                        POST("/api/auth/login"),

                        // Call authHandler.login(request)
                        authHandler::login
                );
    }
}
