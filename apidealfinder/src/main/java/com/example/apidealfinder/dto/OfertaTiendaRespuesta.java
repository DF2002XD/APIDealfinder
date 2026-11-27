package com.example.apidealfinder.dto;

import java.math.BigDecimal;

/** Precio de un juego en una tienda concreta, dentro de la ficha del juego. */
public record OfertaTiendaRespuesta(String dealId, String tiendaId, String tiendaNombre, String tiendaLogoUrl,
		BigDecimal precio, BigDecimal precioNormal, BigDecimal descuento, String enlace) {
}
