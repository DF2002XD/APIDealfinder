package com.example.apidealfinder.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RecuperarRequest(@JsonAlias("email") @NotBlank @Email String correo) {
}
