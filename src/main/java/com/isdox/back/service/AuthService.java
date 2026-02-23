package com.isdox.back.service;

import com.isdox.back.domain.User;
import com.isdox.back.dto.TokenRequest;
import com.isdox.back.dto.TokenResponse;
import com.isdox.back.repository.UserRepository;
import com.isdox.back.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public TokenResponse authenticate(TokenRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow();
        
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.email());

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("roles", user.getRoles());

        String jwtToken = jwtService.generateToken(extraClaims, userDetails);

        return new TokenResponse(jwtToken, jwtService.getExpirationTime());
    }
}
