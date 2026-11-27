package com.example.apidealfinder.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record ActualizarPresupuestoRequest(
		@NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal importe,
		boolean repetir) {
}
