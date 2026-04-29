package com.isdox.back.service;

import com.isdox.back.domain.User;
import com.isdox.back.dto.auth.TokenRequest;
import com.isdox.back.dto.auth.TokenResponse;
import com.isdox.back.security.jwt.JwtService;
import com.isdox.back.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public TokenResponse authenticate(TokenRequest request) {
        log.info("Starting authentication process for user: {}", request.email());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        SecurityUser securityUser = (SecurityUser) authentication.getPrincipal();
        User user = securityUser.getUser();

        Map<String, Object> extraClaims = buildJwtClaims(user);

        String jwtToken = jwtService.generateToken(extraClaims, securityUser);

        log.info("Successfully authenticated user: {} with roles: {}", user.getId(), user.getRoles());
        return new TokenResponse(jwtToken, jwtService.getExpirationTime());
    }

    private Map<String, Object> buildJwtClaims(User user) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("roles", user.getRoles());
        extraClaims.put("tenantId", user.getInstitutionId());
        return extraClaims;
    }
}
