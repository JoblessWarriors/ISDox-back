package com.isdox.back.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Standardized error response payload")
public record ErrorResponse(
    @Schema(description = "Timestamp when the error occurred", example = "2026-03-11T00:58:24.123Z")
    LocalDateTime timestamp,
    @Schema(description = "HTTP status code", example = "400")
    int status,
    @Schema(description = "Short error category name", example = "Bad Request")
    String error,
    @Schema(description = "Detailed error message", example = "Validation failure on email field")
    String message,
    @Schema(description = "API endpoint path where error occurred", example = "/api/v1/tokens")
    String path
) {}
