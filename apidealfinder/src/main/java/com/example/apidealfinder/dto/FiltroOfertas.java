package com.example.apidealfinder.dto;

import java.math.BigDecimal;

/**
 * Filtros de GET /ofertas tal como llegan de la aplicación. OfertaService los valida y los traduce a CheapShark.
 *
 * @param tiendas       ids de tienda separados por comas; si se indica, manda sobre soloFavoritas
 * @param soloFavoritas usa las tiendas favoritas de la persona (si no tiene ninguna, no filtra)
 * @param unaPorJuego   si un juego sale en varias tiendas, deja solo la primera (la mejor según el orden)
 */
public record FiltroOfertas(String titulo, String tiendas, boolean soloFavoritas, BigDecimal precioMin,
		BigDecimal precioMax, boolean soloGratis, boolean soloEnOferta, Integer metacriticMin, String orden,
		int pagina, int tamanio, boolean unaPorJuego) {
}
