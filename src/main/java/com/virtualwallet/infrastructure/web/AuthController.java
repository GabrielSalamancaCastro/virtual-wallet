package com.virtualwallet.infrastructure.web;

import com.virtualwallet.application.auth.LoginUseCase;
import com.virtualwallet.application.auth.RegisterUserUseCase;
import com.virtualwallet.domain.user.User;
import com.virtualwallet.infrastructure.security.JwtProperties;
import com.virtualwallet.infrastructure.security.JwtService;
import com.virtualwallet.infrastructure.web.dto.AuthResponse;
import com.virtualwallet.infrastructure.web.dto.LoginRequest;
import com.virtualwallet.infrastructure.web.dto.RegisterRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegisterUserUseCase registerUserUseCase;
    private final LoginUseCase loginUseCase;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = registerUserUseCase.execute(new RegisterUserUseCase.Command(
                request.email(),
                request.password(),
                request.phone(),
                request.fullName(),
                request.documentType(),
                request.documentNumber()));

        String token = jwtService.generateAccessToken(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.of(
                token,
                jwtProperties.accessTokenTtlSeconds(),
                user.getId().value(),
                user.getEmail().value()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        User user = loginUseCase.execute(request.email(), request.password());
        String token = jwtService.generateAccessToken(user);
        return ResponseEntity.ok(AuthResponse.of(
                token,
                jwtProperties.accessTokenTtlSeconds(),
                user.getId().value(),
                user.getEmail().value()));
    }
}
