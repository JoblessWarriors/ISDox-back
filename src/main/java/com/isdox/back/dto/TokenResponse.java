package com.isdox.back.dto;

public record TokenResponse(
    String token,
    long expiresIn
) {}
