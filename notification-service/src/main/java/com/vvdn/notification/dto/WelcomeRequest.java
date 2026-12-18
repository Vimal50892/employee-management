package com.vvdn.notification.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record WelcomeRequest(
        @NotNull Long employeeId,
        @NotBlank String name,
        @NotBlank @Email String email
) {}