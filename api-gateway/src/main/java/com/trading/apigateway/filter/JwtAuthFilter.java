package com.trading.apigateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Key;

@Component
@Slf4j
public class JwtAuthFilter extends AbstractGatewayFilterFactory<JwtAuthFilter.Config> {

    @Value("${jwt.secret_key}")
    private String secretKey;

    public JwtAuthFilter(){
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getPath().toString();

            // skip JWT for public endpoints

            if (isPublicEndpoint(path)) {
                log.debug("Public endpoint - skip JWT: {}", path);
                return chain.filter(exchange);
            }

            String authHeader = request.getHeaders().containsHeader("Authorization") ?
                    request.getHeaders().getFirst("Authorization") : null;
            if (authHeader == null || authHeader.isBlank()) {
                log.warn("Missing Authorization header for path: {}", path);
                return unauthorizedResponse(exchange, "Authorization header is missing");
            }

            if (!authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
                log.warn("Invalid Authorization header for path: {}", path);
                return unauthorizedResponse(exchange, "Invalid Authorization header");
            }

            String token = authHeader.substring(7);
            if (token.isBlank()) {
                log.warn("Empty JWT token for path: {}", path);
                return unauthorizedResponse(exchange, "Invalid Authorization header");
            }

            try {
                Claims claims = extractClaims(token);

                String userId = claims.get("userId", String.class);
                if (userId == null || userId.isBlank()) {
                    log.warn("JWT does not contain a valid userId for path: {}", path);
                    return unauthorizedResponse(exchange, "Invalid JWT claims");
                }

                log.debug("JWT validated for userId: {}", userId);

                ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                        .header("X-User-Id", userId)
                        .build();
                return chain.filter(
                        exchange.mutate()
                                .request(modifiedRequest)
                                .build());
            } catch (Exception e) {
                log.error("JWT validation failed for path: {}, error: {}", path, e.getMessage());
                return unauthorizedResponse(exchange, "Invalid or expired JWT token");
            }
        };
    }

    private boolean isPublicEndpoint(String path) {
        return path.contains("/register") ||
                path.contains("/login") ||
                path.contains("/health") ||
                path.contains("/ws");
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String message) {
        log.warn("Unauthorized access attempt: {}", message);

        exchange.getResponse()
                .setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }


    public static class Config {
        // Configuration properties for the filter can be added here if needed
    }

}
