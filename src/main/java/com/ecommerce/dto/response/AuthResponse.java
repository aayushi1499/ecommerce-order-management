package com.ecommerce.dto.response;

import java.util.UUID;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    UUID userId,
    String name,
    String email,
    String role
) {}
