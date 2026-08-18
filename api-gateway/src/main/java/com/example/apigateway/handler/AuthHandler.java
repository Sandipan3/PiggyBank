package com.example.apigateway.handler;

import com.example.apigateway.dto.ApiResponse;
import com.example.apigateway.dto.AuthRequest;
import com.example.apigateway.dto.AuthResponse;
import com.example.apigateway.dto.UserRegisterRequest;
import com.example.apigateway.filter.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthHandler {

    private final WebClient webClient;
    private final JwtService jwtService;

    private static final String USER_SERVICE_URL =
            "http://user-service:8081/api/auth";

    public Mono<ServerResponse> register(ServerRequest request) {
        return request.bodyToMono(UserRegisterRequest.class)
                .flatMap(this::callUserServiceForRegistration)
                .onErrorResume(this::handleError);
    }

    public Mono<ServerResponse> login(ServerRequest request) {
        return request.bodyToMono(AuthRequest.class)
                .flatMap(this::callUserServiceForLogin)
                .onErrorResume(this::handleError);
    }


    private Mono<ServerResponse> callUserServiceForRegistration(UserRegisterRequest registerRequest) {
        log.info("Registering user: {}", registerRequest.getEmail());

        return webClient.post()
                .uri(USER_SERVICE_URL + "/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(registerRequest)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<AuthResponse>>() {})
                .flatMap(response -> {
                    HttpStatus status = response.isSuccess() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
                    return ServerResponse.status(status).bodyValue(response);
                });
    }


    private Mono<ServerResponse> callUserServiceForLogin(AuthRequest loginRequest) {
        log.info("Login attempt for email: {}", loginRequest.getEmail());

        return webClient.post()
                .uri(USER_SERVICE_URL + "/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(loginRequest)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ApiResponse<AuthResponse>>() {})
                .flatMap(response -> {
                    if (response.isSuccess() && response.getData() != null) {
                        AuthResponse userData = response.getData();

                        String token = jwtService.generateToken(
                                userData.getEmail(),
                                userData.getUserId(),
                                userData.getRole()
                        );
                        userData.setToken(token);

                        return ServerResponse.ok()
                                .bodyValue(ApiResponse.success("Login successful", userData));
                    }

                    return ServerResponse.status(HttpStatus.UNAUTHORIZED)
                            .bodyValue(ApiResponse.error("Invalid credentials", null));
                });
    }

    private Mono<ServerResponse> handleError(Throwable error) {
        log.error("Error occurred: {}", error.getMessage());
        return ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .bodyValue(ApiResponse.error("Service error: " + error.getMessage(), null));
    }
}

