package com.example.apidealfinder.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.apidealfinder.cheapshark.CheapSharkClient;
import com.example.apidealfinder.cheapshark.CheapSharkClient.PaginaCruda;
import com.example.apidealfinder.cheapshark.TtlCache;
import com.example.apidealfinder.dto.FiltroOfertas;
import com.example.apidealfinder.dto.JuegoRespuesta;
import com.example.apidealfinder.dto.OfertaRespuesta;
import com.example.apidealfinder.dto.OfertaTiendaRespuesta;
import com.example.apidealfinder.dto.OrdenOfertas;
import com.example.apidealfinder.dto.PaginaOfertasRespuesta;
import com.example.apidealfinder.dto.TiendaRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.TiendaFavoritaRepository;

/**
 * Intermediario con CheapShark: traduce los filtros de la aplicación a sus parámetros, normaliza sus respuestas
 * (todo llega como texto) y guarda en memoria lo ya pedido para no pasarse de sus límites de peticiones.
 */
@Service
public class OfertaService {

	/** CheapShark solo da precios en dólares. */
	public static final String MONEDA = "USD";

	private static final String SITIO = "https://www.cheapshark.com";
	private static final String ENLACE_OFERTA = SITIO + "/redirect?dealID=";
	private static final Pattern LISTA_TIENDAS = Pattern.compile("\\d{1,4}(,\\d{1,4}){0,49}");
	private static final Pattern ID_JUEGO = Pattern.compile("\\d{1,10}");
	private static final int TAMANIO_MAXIMO = 60;

	private final CheapSharkClient cheapShark;
	private final DeseoRepository deseos;
	private final TiendaFavoritaRepository tiendasFavoritas;
	private final TtlCache<PaginaCruda> cacheOfertas;
	private final TtlCache<Map<String, Object>> cacheJuegos;
	private final TtlCache<List<TiendaRespuesta>> cacheTiendas;

	public OfertaService(CheapSharkClient cheapShark, DeseoRepository deseos, TiendaFavoritaRepository tiendasFavoritas,
			@Value("${cheapshark.cache-segundos:300}") long cacheSegundos) {
		this.cheapShark = cheapShark;
		this.deseos = deseos;
		this.tiendasFavoritas = tiendasFavoritas;
		Duration ttl = Duration.ofSeconds(cacheSegundos);
		this.cacheOfertas = new TtlCache<>(ttl, 500);
		this.cacheJuegos = new TtlCache<>(ttl, 500);
		this.cacheTiendas = new TtlCache<>(Duration.ofHours(1), 1);
	}

	public PaginaOfertasRespuesta ofertas(Long usuarioId, FiltroOfertas f) {
		Map<String, String> parametros = parametros(usuarioId, f);
		String clave = new TreeMap<>(parametros).toString();
		PaginaCruda cruda = cacheOfertas.obtener(clave).orElse(null);
		if (cruda == null) {
			cruda = cheapShark.ofertas(parametros);
			cacheOfertas.guardar(clave, cruda);
		}

		Map<String, TiendaRespuesta> tiendas = tiendasPorId();
		List<OfertaRespuesta> ofertas = new ArrayList<>();
		Set<String> juegosVistos = new HashSet<>();
		for (Map<String, Object> o : cruda.ofertas()) {
			OfertaRespuesta oferta = aOferta(o, tiendas);
			if (oferta == null || !cumple(oferta, f)) {
				continue;
			}
			if (f.unaPorJuego() && !juegosVistos.add(oferta.gameId())) {
				continue;
			}
			ofertas.add(oferta);
		}
		// Si CheapShark no dijo cuántas páginas hay, se supone que hay más mientras la página venga llena.
		// Con el total informado se es generoso: a lo sumo se pide una última página vacía.
		boolean hayMas = cruda.totalPaginas() > 0 ? f.pagina() + 1 < cruda.totalPaginas()
			: cruda.ofertas().size() >= f.tamanio();
		return new PaginaOfertasRespuesta(ofertas, f.pagina(), f.tamanio(), cruda.totalPaginas(), hayMas, MONEDA);
	}

	public JuegoRespuesta juego(Long usuarioId, String gameId) {
		if (gameId == null || !ID_JUEGO.matcher(gameId).matches()) {
			throw invalido("gameId", "debe ser un identificador numérico de CheapShark");
		}
		Map<String, Object> cruda = cacheJuegos.obtener(gameId).orElse(null);
		if (cruda == null) {
			cruda = cheapShark.juego(gameId);
			if (cruda == null) {
				throw new ApiException(HttpStatus.NOT_FOUND, "JUEGO_NO_ENCONTRADO", "CheapShark no conoce ese juego");
			}
			cacheJuegos.guardar(gameId, cruda);
		}
		Map<String, Object> info = mapa(cruda.get("info"));
		Map<String, Object> minimo = mapa(cruda.get("cheapestPriceEver"));
		Map<String, TiendaRespuesta> tiendas = tiendasPorId();
		List<OfertaTiendaRespuesta> ofertas = lista(cruda.get("deals")).stream()
			.map(d -> aOfertaTienda(d, tiendas))
			.filter(Objects::nonNull)
			.sorted(Comparator.comparing(OfertaTiendaRespuesta::precio))
			.toList();
		return new JuegoRespuesta(gameId, texto(info.get("title")), texto(info.get("thumb")), dinero(minimo.get("price")),
			fecha(minimo.get("date")), deseos.existsByUsuarioIdAndGameId(usuarioId, gameId), MONEDA, ofertas);
	}

	/** Tiendas activas, con los mismos ids que usan las tiendas favoritas. */
	public List<TiendaRespuesta> tiendas() {
		return catalogoTiendas().stream().filter(TiendaRespuesta::activa).toList();
	}

	/** Catálogo completo, incluidas las tiendas inactivas que ya pueden estar guardadas como favoritas. */
	public List<TiendaRespuesta> catalogoTiendas() {
		return todasLasTiendas();
	}

	// ------------------------------------------------------------------ filtros -> parámetros de CheapShark

	private Map<String, String> parametros(Long usuarioId, FiltroOfertas f) {
		if (f.pagina() < 0 || f.pagina() > 10_000) {
			throw invalido("pagina", "debe estar entre 0 y 10000");
		}
		if (f.tamanio() < 1 || f.tamanio() > TAMANIO_MAXIMO) {
			throw invalido("tamanio", "debe estar entre 1 y " + TAMANIO_MAXIMO);
		}
		String titulo = f.titulo() == null ? "" : f.titulo().trim();
		if (titulo.length() > 100) {
			throw invalido("titulo", "admite hasta 100 caracteres");
		}
		BigDecimal min = f.precioMin();
		BigDecimal max = f.precioMax();
		if ((min != null && min.signum() < 0) || (max != null && max.signum() < 0)) {
			throw invalido("precio", "no puede ser negativo");
		}
		if (min != null && max != null && min.compareTo(max) > 0) {
			throw invalido("precioMin", "no puede ser mayor que precioMax");
		}
		Integer metacritic = f.metacriticMin();
		if (metacritic != null && (metacritic < 0 || metacritic > 100)) {
			throw invalido("metacriticMin", "debe estar entre 0 y 100");
		}
		OrdenOfertas orden = OrdenOfertas.de(f.orden());
		String tiendas = tiendasPedidas(usuarioId, f);

		Map<String, String> p = new LinkedHashMap<>();
		p.put("pageNumber", String.valueOf(f.pagina()));
		p.put("pageSize", String.valueOf(f.tamanio()));
		p.put("sortBy", orden.campo());
		p.put("desc", orden.descendente() ? "1" : "0");
		if (!titulo.isEmpty()) {
			p.put("title", titulo);
		}
		if (tiendas != null) {
			p.put("storeID", tiendas);
		}
		// CheapShark solo entiende precios enteros: se le pide un margen y luego se ajusta aquí (ver cumple)
		if (min != null && min.signum() > 0) {
			p.put("lowerPrice", min.setScale(0, RoundingMode.FLOOR).toPlainString());
		}
		if (f.soloGratis()) {
			p.put("upperPrice", "0");
		} else if (max != null) {
			p.put("upperPrice", max.setScale(0, RoundingMode.CEILING).toPlainString());
		}
		if (f.soloEnOferta()) {
			p.put("onSale", "1");
		}
		if (metacritic != null && metacritic > 0) {
			p.put("metacritic", String.valueOf(metacritic));
		}
		return p;
	}

	private String tiendasPedidas(Long usuarioId, FiltroOfertas f) {
		String pedidas = f.tiendas() == null ? "" : f.tiendas().replace(" ", "");
		if (!pedidas.isEmpty()) {
			if (!LISTA_TIENDAS.matcher(pedidas).matches()) {
				throw invalido("tiendas", "debe ser una lista de ids separados por comas");
			}
			return pedidas;
		}
		if (f.soloFavoritas()) {
			List<String> favoritas = tiendasFavoritas.findByIdUsuarioId(usuarioId).stream()
				.map(t -> t.getId().getTiendaId())
				.sorted()
				.toList();
			return favoritas.isEmpty() ? null : String.join(",", favoritas);
		}
		return null;
	}

	/** Ajuste exacto de lo que CheapShark no puede filtrar: precios con decimales y "solo en oferta". */
	private static boolean cumple(OfertaRespuesta o, FiltroOfertas f) {
		BigDecimal precio = o.precioOferta();
		if (f.precioMin() != null && precio.compareTo(f.precioMin()) < 0) {
			return false;
		}
		BigDecimal tope = f.soloGratis() ? BigDecimal.ZERO : f.precioMax();
		if (tope != null && precio.compareTo(tope) > 0) {
			return false;
		}
		return !f.soloEnOferta() || o.enOferta();
	}

	// ------------------------------------------------------------------ tiendas

	private List<TiendaRespuesta> todasLasTiendas() {
		List<TiendaRespuesta> guardadas = cacheTiendas.obtener("tiendas").orElse(null);
		if (guardadas != null) {
			return guardadas;
		}
		List<TiendaRespuesta> nuevas = cheapShark.tiendas().stream().map(OfertaService::aTienda).filter(Objects::nonNull).toList();
		cacheTiendas.guardar("tiendas", nuevas);
		return nuevas;
	}

	/** Los nombres son un extra: si no se pueden obtener, las ofertas se sirven igualmente, sin nombre de tienda. */
	private Map<String, TiendaRespuesta> tiendasPorId() {
		try {
			return todasLasTiendas().stream().collect(Collectors.toMap(TiendaRespuesta::id, t -> t, (a, b) -> a));
		} catch (ApiException e) {
			return Map.of();
		}
	}

	private static TiendaRespuesta aTienda(Map<String, Object> t) {
		String id = texto(t.get("storeID"));
		String nombre = texto(t.get("storeName"));
		if (id == null || nombre == null) {
			return null;
		}
		Map<String, Object> imagenes = mapa(t.get("images"));
		return new TiendaRespuesta(id, nombre, "1".equals(texto(t.get("isActive"))), absoluta(texto(imagenes.get("logo"))),
			absoluta(texto(imagenes.get("icon"))), absoluta(texto(imagenes.get("banner"))));
	}

	// ------------------------------------------------------------------ conversión de las respuestas

	private static OfertaRespuesta aOferta(Map<String, Object> o, Map<String, TiendaRespuesta> tiendas) {
		String dealId = texto(o.get("dealID"));
		String gameId = texto(o.get("gameID"));
		String titulo = texto(o.get("title"));
		BigDecimal precio = dinero(o.get("salePrice"));
		if (dealId == null || gameId == null || titulo == null || precio == null) {
			return null;
		}
		BigDecimal normal = dinero(o.get("normalPrice"));
		String tiendaId = texto(o.get("storeID"));
		TiendaRespuesta tienda = tiendaId == null ? null : tiendas.get(tiendaId);
		Integer metacritic = entero(o.get("metacriticScore"));
		if (metacritic != null && metacritic <= 0) {
			metacritic = null;
		}
		return new OfertaRespuesta(dealId, gameId, titulo, texto(o.get("thumb")), tiendaId,
			tienda == null ? null : tienda.nombre(), precio, normal == null ? precio : normal, descuento(o.get("savings")),
			metacritic, "1".equals(texto(o.get("isOnSale"))), ENLACE_OFERTA + dealId);
	}

	private static OfertaTiendaRespuesta aOfertaTienda(Map<String, Object> d, Map<String, TiendaRespuesta> tiendas) {
		String dealId = texto(d.get("dealID"));
		String tiendaId = texto(d.get("storeID"));
		BigDecimal precio = dinero(d.get("price"));
		if (dealId == null || tiendaId == null || precio == null) {
			return null;
		}
		BigDecimal normal = dinero(d.get("retailPrice"));
		TiendaRespuesta tienda = tiendas.get(tiendaId);
		return new OfertaTiendaRespuesta(dealId, tiendaId, tienda == null ? null : tienda.nombre(),
			tienda == null ? null : tienda.logoUrl(), precio, normal == null ? precio : normal, descuento(d.get("savings")),
			ENLACE_OFERTA + dealId);
	}

	private static String absoluta(String ruta) {
		if (ruta == null) {
			return null;
		}
		if (ruta.startsWith("http")) {
			return ruta;
		}
		return SITIO + (ruta.startsWith("/") ? ruta : "/" + ruta);
	}

	private static String texto(Object o) {
		if (o == null) {
			return null;
		}
		String s = o.toString().trim();
		return s.isEmpty() ? null : s;
	}

	private static BigDecimal decimal(Object o) {
		String s = texto(o);
		if (s == null) {
			return null;
		}
		try {
			return new BigDecimal(s);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static BigDecimal dinero(Object o) {
		BigDecimal d = decimal(o);
		return d == null ? null : d.setScale(2, RoundingMode.HALF_UP);
	}

	private static BigDecimal descuento(Object o) {
		BigDecimal d = decimal(o);
		return d == null ? BigDecimal.ZERO.setScale(2) : d.setScale(2, RoundingMode.HALF_UP);
	}

	private static Integer entero(Object o) {
		BigDecimal d = decimal(o);
		return d == null ? null : d.intValue();
	}

	/** CheapShark da las fechas en segundos desde 1970. */
	private static LocalDate fecha(Object o) {
		BigDecimal d = decimal(o);
		if (d == null || d.signum() <= 0) {
			return null;
		}
		return Instant.ofEpochSecond(d.longValue()).atZone(ZoneOffset.UTC).toLocalDate();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> mapa(Object o) {
		return o instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
	}

	private static List<Map<String, Object>> lista(Object o) {
		if (!(o instanceof List<?> l)) {
			return List.of();
		}
		return l.stream().filter(e -> e instanceof Map<?, ?>).map(OfertaService::mapa).toList();
	}

	private static ApiException invalido(String campo, String mensaje) {
		return new ApiException(HttpStatus.BAD_REQUEST, "VALIDACION", campo + ": " + mensaje);
	}
}
