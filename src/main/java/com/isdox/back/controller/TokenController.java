package com.isdox.back.controller;

import com.isdox.back.dto.TokenRequest;
import com.isdox.back.dto.TokenResponse;
import com.isdox.back.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tokens")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and Token Management")
public class TokenController {

    private final AuthService authService;

    @PostMapping
    @Operation(summary = "Generate access token", description = "Authenticate user and return JWT token")
    public ResponseEntity<TokenResponse> createToken(@RequestBody @Valid TokenRequest request) {
        return ResponseEntity.ok(authService.authenticate(request));
    }
}
