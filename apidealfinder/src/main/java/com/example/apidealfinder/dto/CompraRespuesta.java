package com.example.apidealfinder.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.apidealfinder.model.Compra;

public record CompraRespuesta(Long id, String gameId, String titulo, String tiendaId, BigDecimal precio, String moneda,
		LocalDateTime fecha) {

	public static CompraRespuesta de(Compra c) {
		return new CompraRespuesta(c.getId(), c.getGameId(), c.getTitulo(), c.getTiendaId(), c.getPrecio(),
			c.getMoneda(), c.getFecha());
	}
}
