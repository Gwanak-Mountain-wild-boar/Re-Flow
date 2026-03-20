package com.a103.backend.auth.dto.response;

import com.a103.backend.user.entity.User;

public record LoginResponse(
        String accessToken,
        Integer userId,
        String name,
        User.RoleType role
) {
}
