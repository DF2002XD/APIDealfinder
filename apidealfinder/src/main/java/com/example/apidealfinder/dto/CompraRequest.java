package com.example.apidealfinder.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * moneda es opcional (por defecto, la de la persona usuaria).
 * confirmarExceso = true permite registrar una compra que supera el saldo disponible.
 */
public record CompraRequest(
		@NotBlank @Size(max = 20) String gameId,
		@NotBlank @Size(max = 200) String titulo,
		@NotBlank @Size(max = 10) String tiendaId,
		@NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal precio,
		@Pattern(regexp = "^[A-Z]{3}$", message = "Código de moneda de tres letras mayúsculas") String moneda,
		boolean confirmarExceso) {
}
