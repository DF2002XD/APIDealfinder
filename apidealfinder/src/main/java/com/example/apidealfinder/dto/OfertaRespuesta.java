package com.example.apidealfinder.dto;

import java.math.BigDecimal;

/**
 * Una oferta de un juego en una tienda. Los precios están en dólares (CheapShark solo ofrece USD) y el descuento
 * es un porcentaje. enlace lleva a la tienda a través de CheapShark, como piden sus condiciones de uso.
 */
public record OfertaRespuesta(String dealId, String gameId, String titulo, String thumbUrl, String tiendaId,
		String tiendaNombre, BigDecimal precioOferta, BigDecimal precioNormal, BigDecimal descuento,
		Integer metacritic, boolean enOferta, String enlace) {
}
