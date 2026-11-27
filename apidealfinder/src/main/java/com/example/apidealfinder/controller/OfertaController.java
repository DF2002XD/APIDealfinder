package com.example.apidealfinder.controller;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.example.apidealfinder.dto.FiltroOfertas;
import com.example.apidealfinder.dto.JuegoRespuesta;
import com.example.apidealfinder.dto.PaginaOfertasRespuesta;
import com.example.apidealfinder.dto.TiendaRespuesta;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.OfertaService;
import lombok.RequiredArgsConstructor;

/** Ofertas, fichas de juego y tiendas, obtenidas de CheapShark a través de este servidor. */
@RestController
@RequiredArgsConstructor
public class OfertaController {

	private final OfertaService ofertas;

	@GetMapping({"/ofertas", "/api/deals"})
	public PaginaOfertasRespuesta listar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@RequestParam(name = "titulo", required = false) String titulo,
			@RequestParam(name = "query", required = false) String query,
			@RequestParam(name = "title", required = false) String title,
			@RequestParam(name = "tiendas", required = false) String tiendas,
			@RequestParam(name = "storeIds", required = false) String storeIds,
			@RequestParam(name = "storeId", required = false) String storeId,
			@RequestParam(name = "stores", required = false) String stores,
			@RequestParam(name = "soloFavoritas", defaultValue = "false") boolean soloFavoritas,
			@RequestParam(name = "precioMin", required = false) BigDecimal precioMin,
			@RequestParam(name = "minPrice", required = false) BigDecimal minPrice,
			@RequestParam(name = "precioMax", required = false) BigDecimal precioMax,
			@RequestParam(name = "maxPrice", required = false) BigDecimal maxPrice,
			@RequestParam(name = "soloGratis", defaultValue = "false") boolean soloGratis,
			@RequestParam(name = "freeOnly", required = false) Boolean freeOnly,
			@RequestParam(name = "soloEnOferta", defaultValue = "false") boolean soloEnOferta,
			@RequestParam(name = "onSale", required = false) Boolean onSale,
			@RequestParam(name = "metacriticMin", required = false) Integer metacriticMin,
			@RequestParam(name = "metacritic", required = false) Integer metacritic,
			@RequestParam(name = "orden", required = false) String orden,
			@RequestParam(name = "sort", required = false) String sort,
			@RequestParam(name = "sortBy", required = false) String sortBy,
			@RequestParam(name = "desc", required = false) Boolean desc,
			@RequestParam(name = "pagina", defaultValue = "0") int pagina,
			@RequestParam(name = "tamanio", defaultValue = "20") int tamanio,
			@RequestParam(name = "page", required = false) Integer page,
			@RequestParam(name = "size", required = false) Integer size,
			@RequestParam(name = "unaPorJuego", defaultValue = "true") boolean unaPorJuego) {
		String termino = query != null ? query : title != null ? title : titulo;
		String tiendasSolicitadas = storeIds != null ? storeIds : storeId != null ? storeId
			: stores != null ? stores : tiendas;
		int paginaSolicitada = page != null ? page : pagina;
		int tamanioSolicitado = size != null ? size : tamanio;
		BigDecimal precioMinimo = minPrice != null ? minPrice : precioMin;
		BigDecimal precioMaximo = maxPrice != null ? maxPrice : precioMax;
		boolean soloGratisSolicitado = freeOnly != null ? freeOnly : soloGratis;
		boolean soloEnOfertaSolicitado = onSale != null ? onSale : soloEnOferta;
		Integer metacriticSolicitado = metacritic != null ? metacritic : metacriticMin;
		String ordenSolicitado = orden != null ? orden : sort != null ? sort : sortBy;
		if (orden == null && sort == null && sortBy != null && isCheapSharkSort(sortBy)) {
			ordenSolicitado = traducirOrdenCheapShark(sortBy, Boolean.TRUE.equals(desc));
		}
		return ofertas.ofertas(usuario.id(), new FiltroOfertas(termino, tiendasSolicitadas, soloFavoritas, precioMinimo,
			precioMaximo, soloGratisSolicitado, soloEnOfertaSolicitado, metacriticSolicitado, ordenSolicitado,
			paginaSolicitada, tamanioSolicitado, unaPorJuego));
	}

	private static boolean isCheapSharkSort(String sortBy) {
		return switch (sortBy.trim().toLowerCase()) {
			case "dealrating", "price", "recent", "savings" -> true;
			default -> false;
		};
	}

	private static String traducirOrdenCheapShark(String sortBy, boolean descendente) {
		return switch (sortBy.trim().toLowerCase()) {
			case "dealrating" -> "MEJOR_OFERTA";
			case "price" -> descendente ? "MAYOR_PRECIO" : "MENOR_PRECIO";
			case "recent" -> "RECIENTES";
			case "savings" -> "MAYOR_DESCUENTO";
			default -> throw new IllegalArgumentException("Orden CheapShark no reconocido: " + sortBy);
		};
	}

	@GetMapping({"/juegos/{gameId}", "/api/deals/{gameId}"})
	public JuegoRespuesta juego(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@PathVariable("gameId") String gameId) {
		return ofertas.juego(usuario.id(), gameId);
	}

	@GetMapping({"/tiendas", "/api/stores"})
	public List<TiendaRespuesta> tiendas() {
		return ofertas.tiendas();
	}
}
