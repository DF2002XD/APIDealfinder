package com.example.apidealfinder.dto;

import java.math.BigDecimal;

import com.example.apidealfinder.model.Periodo;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** mes es obligatorio solo si el periodo es MENSUAL. */
public record PresupuestoRequest(
		@NotNull Periodo periodo,
		@NotNull @Min(2000) @Max(2100) Integer anio,
		@Min(1) @Max(12) Integer mes,
		@NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal importe,
		boolean repetir) {
}
