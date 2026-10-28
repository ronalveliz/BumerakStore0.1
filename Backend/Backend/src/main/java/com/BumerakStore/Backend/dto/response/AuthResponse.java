package com.BumerakStore.Backend.dto.response;

public record AuthResponse(
        String token,
        String email,
        String rol
)
{}