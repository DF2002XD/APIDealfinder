package com.example.apidealfinder.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RestablecerRequest(
		@JsonAlias("email") @NotBlank @Email String correo,
		@JsonAlias({"code", "token"}) @NotBlank @Pattern(regexp = "[0-9]{6}") String codigo,
		@JsonAlias("newPassword") @NotBlank @Size(min = 8, max = 72) String nuevaContrasena) {
}
