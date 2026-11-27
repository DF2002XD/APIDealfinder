package com.example.apidealfinder.dto;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Todos los campos son opcionales: los que van a null no se modifican. */
public record ActualizarPerfilRequest(
		@Email @Size(max = 120) String correo,
		@Pattern(regexp = "^[A-Z]{3}$", message = "Código de moneda de tres letras mayúsculas, por ejemplo EUR") String moneda,
		Boolean avisosOfertas,
		@Size(max = 50) List<@NotBlank @Size(max = 120) String> tiendasPreferidas) {
}
