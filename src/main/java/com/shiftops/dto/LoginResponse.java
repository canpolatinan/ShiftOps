package com.shiftops.dto;

import com.shiftops.entity.Role;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String username,
        String displayName,
        Role role
) {
}
