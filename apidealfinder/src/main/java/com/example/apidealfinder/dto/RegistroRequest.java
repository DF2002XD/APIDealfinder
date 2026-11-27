package com.example.apidealfinder.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroRequest(
		@NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "^[A-Za-z0-9_.-]+$", message = "Solo letras, números, punto, guion y guion bajo") String nombreUsuario,
		@NotBlank @Email @Size(max = 120) String correo,
		@NotBlank @Size(min = 8, max = 72) String contrasena) {
}
