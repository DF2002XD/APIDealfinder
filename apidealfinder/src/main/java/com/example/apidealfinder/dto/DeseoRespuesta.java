package com.example.apidealfinder.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.apidealfinder.model.Deseo;

public record DeseoRespuesta(Long id, String gameId, String titulo, String thumbUrl, BigDecimal precioReferencia,
		LocalDateTime fechaAlta) {

	public static DeseoRespuesta de(Deseo d) {
		return new DeseoRespuesta(d.getId(), d.getGameId(), d.getTitulo(), d.getThumbUrl(), d.getPrecioReferencia(),
			d.getFechaAlta());
	}
}
