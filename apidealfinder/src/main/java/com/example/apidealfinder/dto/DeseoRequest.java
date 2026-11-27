package com.example.apidealfinder.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeseoRequest(
		@NotBlank @Size(max = 20) String gameId,
		@NotBlank @Size(max = 200) String titulo,
		@Size(max = 500) String thumbUrl,
		@DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal precioReferencia) {
}
