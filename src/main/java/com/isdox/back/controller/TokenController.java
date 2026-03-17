package com.isdox.back.controller;

import com.isdox.back.dto.auth.TokenRequest;
import com.isdox.back.dto.auth.TokenResponse;
import com.isdox.back.exception.ErrorResponse;
import com.isdox.back.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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
    @Operation(summary = "Generate access token", description = "Authenticate user using email and password, and return a JWT bearer token for API access")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token successfully generated"),
            @ApiResponse(responseCode = "400", description = "Validation failure on request payload", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Bad credentials or unauthorized access", 
                         content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<TokenResponse> createToken(@RequestBody @Valid TokenRequest request) {
        return ResponseEntity.ok(authService.authenticate(request));
    }
}
