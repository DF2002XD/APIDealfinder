package com.example.apidealfinder.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de /auth/refrescar y /auth/logout. */
public record TokenRequest(@NotBlank String refreshToken) {
}
