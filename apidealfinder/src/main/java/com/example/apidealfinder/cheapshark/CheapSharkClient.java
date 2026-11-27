package com.example.apidealfinder.cheapshark;

import java.util.List;
import java.util.Map;

/**
 * Acceso a la API pública de CheapShark (https://apidocs.cheapshark.com). Devuelve los datos tal como llegan, como
 * mapas, para que el resto de la aplicación no dependa del formato exacto (CheapShark envía casi todo como texto).
 */
public interface CheapSharkClient {

	/** GET /deals. Los parámetros son los de CheapShark: storeID, pageNumber, pageSize, sortBy, desc, title... */
	PaginaCruda ofertas(Map<String, String> parametros);

	/** GET /games?id=. Devuelve null si CheapShark no conoce el juego. */
	Map<String, Object> juego(String gameId);

	/** GET /stores. */
	List<Map<String, Object>> tiendas();

	/** totalPaginas sale de la cabecera X-Total-Page-Count; es 0 si no llegó. */
	record PaginaCruda(List<Map<String, Object>> ofertas, int totalPaginas) {
	}
}
