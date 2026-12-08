package com.tutorsync.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tutorsync.common.dto.ErrorResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.gateway.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Global JWT authentication filter for API Gateway.
 * Validates Bearer tokens, strips spoofed identity headers, and forwards trusted user headers.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final List<String> OPEN_PREFIXES = List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/refresh",
            "/actuator/",
            "/swagger-ui",
            "/v3/api-docs"
    );

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || isPublicRoute(request.getMethod(), path)) {
            return chain.filter(exchange);
        }

        if (path.contains("/internal/")) {
            return forbidden(exchange, "Internal service endpoints are not accessible externally");
        }

        String token = resolveToken(request, path);
        if (token == null) {
            return unauthorized(exchange, "Missing or malformed Authorization header");
        }

        try {
            Claims claims = jwtService.validateAndParse(token);
            String userId = claims.getSubject();
            String email = claims.get("email", String.class);
            String role = jwtService.extractRole(claims);

            ServerHttpRequest mutated = request.mutate()
                    .headers(headers -> {
                        headers.remove(SecurityConstants.HEADER_USER_ID);
                        headers.remove(SecurityConstants.HEADER_USER_EMAIL);
                        headers.remove(SecurityConstants.HEADER_USER_ROLE);
                        if (userId != null) {
                            headers.add(SecurityConstants.HEADER_USER_ID, userId);
                        }
                        if (email != null) {
                            headers.add(SecurityConstants.HEADER_USER_EMAIL, email);
                        }
                        headers.add(SecurityConstants.HEADER_USER_ROLE, role);
                    })
                    .build();

            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("JWT validation failed for path {}: {}", path, ex.getMessage());
            return unauthorized(exchange, "Invalid or expired JWT token");
        }
    }

    private boolean isPublicRoute(HttpMethod method, String path) {
        if (OPEN_PREFIXES.stream().anyMatch(path::startsWith)) {
            return true;
        }
        if (HttpMethod.GET.equals(method)) {
            return path.equals("/api/tutors")
                    || path.startsWith("/api/tutors/")
                    || path.equals("/api/subjects")
                    || path.startsWith("/api/availability/tutor/");
        }
        return false;
    }

    private String resolveToken(ServerHttpRequest request, String path) {
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(SecurityConstants.BEARER_PREFIX)) {
            return authHeader.substring(SecurityConstants.BEARER_PREFIX.length()).trim();
        }
        // WebSocket handshakes pass token via query param when browsers cannot set custom headers
        if (path.startsWith("/ws/")) {
            return request.getQueryParams().getFirst("token");
        }
        return null;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        return writeError(exchange, HttpStatus.UNAUTHORIZED, message);
    }

    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        return writeError(exchange, HttpStatus.FORBIDDEN, message);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        ErrorResponse body = ErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(exchange.getRequest().getURI().getPath())
                .timestamp(Instant.now())
                .build();

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buffer = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            byte[] fallback = ("{\"status\":" + status.value() + ",\"message\":\"" + status.getReasonPhrase() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(fallback)));
        }
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
