package com.task.gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtEncoder jwtEncoder;
    private final String username;
    private final String password;
    private final long expirationSeconds;

    public AuthController(
            JwtEncoder jwtEncoder,
            @Value("${security.user.username}") String username,
            @Value("${security.user.password}") String password,
            @Value("${security.jwt.expiration-seconds:3600}")
            long expirationSeconds) {

        this.jwtEncoder = jwtEncoder;
        this.username = username;
        this.password = password;
        this.expirationSeconds = expirationSeconds;
    }

    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestBody LoginRequest request) {

        if (request.username() == null ||
                request.password() == null ||
                !username.equals(request.username()) ||
                !password.equals(request.password())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Неверный логин или пароль"
            );
        }

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("rental-api-gateway")
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirationSeconds))
                .claim("scope", "api")
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return Map.of(
                "tokenType", "Bearer",
                "accessToken", token,
                "expiresIn", expirationSeconds
        );
    }

    public record LoginRequest(
            String username,
            String password
    ) {
    }
}