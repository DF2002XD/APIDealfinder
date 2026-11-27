package com.example.apidealfinder.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Ficha de un juego: mínimo histórico y ofertas actuales (de la más barata a la más cara). */
public record JuegoRespuesta(String gameId, String titulo, String thumbUrl, BigDecimal minimoHistorico,
		LocalDate fechaMinimoHistorico, boolean enDeseos, String moneda, List<OfertaTiendaRespuesta> ofertas) {
}
