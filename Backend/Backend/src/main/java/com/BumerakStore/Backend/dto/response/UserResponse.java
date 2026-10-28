package com.BumerakStore.Backend.dto.response;

public record UserResponse(
        Long id,
        String email,
        String nombre,
        String rol
) {}