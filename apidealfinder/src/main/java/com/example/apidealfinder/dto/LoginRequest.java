package com.example.apidealfinder.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String correo, @NotBlank String contrasena, boolean mantenerSesion) {
}
