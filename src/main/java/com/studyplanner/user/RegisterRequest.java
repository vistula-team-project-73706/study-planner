package com.studyplanner.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull(message = "Username is required")
        @Pattern(regexp = "[A-Za-z0-9_]{3,30}",
                message = "Username must have 3-30 letters, numbers or underscores")
        String username,

        @NotNull(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must have 8-72 characters")
        String password) {
}
