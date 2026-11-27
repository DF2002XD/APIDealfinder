package com.example.apidealfinder.dto;

import org.springframework.http.HttpStatus;

import com.example.apidealfinder.exception.ApiException;

/**
 * Órdenes que ofrece la pantalla de filtros y su equivalente en CheapShark (sortBy y desc).
 * <p>
 * OJO: el sentido de desc depende del campo en CheapShark. Aquí se asume que DealRating, Savings y Recent salen
 * "lo mejor primero" con desc=0 y que Price sale de menor a mayor con desc=0. Está por confirmar contra la API
 * real (ver el README); si algún orden saliera al revés, solo hay que cambiar el booleano de esa constante.
 */
public enum OrdenOfertas {

	MEJOR_OFERTA("DealRating", false),
	MENOR_PRECIO("Price", false),
	MAYOR_PRECIO("Price", true),
	RECIENTES("Recent", false),
	MAYOR_DESCUENTO("Savings", false);

	private final String campo;
	private final boolean descendente;

	OrdenOfertas(String campo, boolean descendente) {
		this.campo = campo;
		this.descendente = descendente;
	}

	public String campo() {
		return campo;
	}

	public boolean descendente() {
		return descendente;
	}

	/** Sin valor se usa MEJOR_OFERTA. */
	public static OrdenOfertas de(String texto) {
		if (texto == null || texto.isBlank()) {
			return MEJOR_OFERTA;
		}
		try {
			return valueOf(texto.trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDACION",
				"orden: debe ser MEJOR_OFERTA, MENOR_PRECIO, MAYOR_PRECIO, RECIENTES o MAYOR_DESCUENTO");
		}
	}
}
