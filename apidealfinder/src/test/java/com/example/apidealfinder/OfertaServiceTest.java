package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.example.apidealfinder.cheapshark.CheapSharkClient;
import com.example.apidealfinder.cheapshark.TtlCache;
import com.example.apidealfinder.controller.OfertaController;
import com.example.apidealfinder.dto.FiltroOfertas;
import com.example.apidealfinder.dto.JuegoRespuesta;
import com.example.apidealfinder.dto.OfertaRespuesta;
import com.example.apidealfinder.dto.PaginaOfertasRespuesta;
import com.example.apidealfinder.dto.TiendaRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.TiendaFavorita;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.TiendaFavoritaRepository;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.OfertaService;

/**
 * Intermediario con CheapShark. No necesita red ni base de datos: el cliente y los repositorios son falsos.
 */
class OfertaServiceTest {

	private static final Long USUARIO = 7L;

	private ClienteFalso cheapShark;
	private final Set<String> juegosEnDeseos = new HashSet<>();
	private final List<String> tiendasFavoritas = new ArrayList<>();
	private OfertaService servicio;

	@BeforeEach
	void preparar() {
		cheapShark = new ClienteFalso();
		DeseoRepository deseos = falso(DeseoRepository.class, (metodo, a) -> {
			if (!metodo.equals("existsByUsuarioIdAndGameId")) {
				throw new UnsupportedOperationException(metodo);
			}
			return juegosEnDeseos.contains((String) a[1]);
		});
		TiendaFavoritaRepository favoritas = falso(TiendaFavoritaRepository.class, (metodo, a) -> {
			if (!metodo.equals("findByIdUsuarioId")) {
				throw new UnsupportedOperationException(metodo);
			}
			Usuario u = new Usuario();
			u.setId(USUARIO);
			return tiendasFavoritas.stream().map(id -> new TiendaFavorita(u, id)).toList();
		});
		servicio = new OfertaService(cheapShark, deseos, favoritas, 300);
	}

	// ------------------------------------------------------------------ conversión

	@Test
	void conviertePreciosTextoAlFormatoDeLaApi() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(
			oferta("abc%2B1", "100", "The Witcher", "1", "9.99", "19.99", "50.025013", "88"),
			oferta("def%2B2", "200", "Otro", "7", "5.00", "5.00", "0.000000", "0")), 5);

		PaginaOfertasRespuesta r = servicio.ofertas(USUARIO, filtro().build());

		assertThat(r.ofertas()).hasSize(2);
		OfertaRespuesta primera = r.ofertas().get(0);
		assertThat(primera.gameId()).isEqualTo("100");
		assertThat(primera.titulo()).isEqualTo("The Witcher");
		assertThat(primera.tiendaNombre()).isEqualTo("Steam");
		assertThat(primera.precioOferta()).isEqualByComparingTo("9.99");
		assertThat(primera.precioNormal()).isEqualByComparingTo("19.99");
		assertThat(primera.descuento()).isEqualByComparingTo("50.03");
		assertThat(primera.metacritic()).isEqualTo(88);
		assertThat(primera.enOferta()).isTrue();
		// el dealID ya viene codificado y se reenvía tal cual
		assertThat(primera.enlace()).isEqualTo("https://www.cheapshark.com/redirect?dealID=abc%2B1");
		assertThat(r.ofertas().get(1).metacritic()).isNull();
		assertThat(r.moneda()).isEqualTo("USD");
		assertThat(r.totalPaginas()).isEqualTo(5);
		assertThat(r.hayMas()).isTrue();
	}

	@Test
	void ignoraOfertasIncompletas() {
		Map<String, Object> sinPrecio = oferta("x", "1", "Roto", "1", "1.00", "1.00", "0", "0");
		sinPrecio.remove("salePrice");
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(sinPrecio, oferta("y", "2", "Bueno", "1", "1.00", "2.00", "50", "0")), 1);

		assertThat(servicio.ofertas(USUARIO, filtro().build()).ofertas()).hasSize(1);
	}

	@Test
	void unaPorJuegoDejaSoloLaPrimeraOfertaDeCadaJuego() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(
			oferta("a", "100", "Juego", "1", "5.00", "10.00", "50", "0"),
			oferta("b", "100", "Juego", "7", "6.00", "10.00", "40", "0"),
			oferta("c", "200", "Otro", "1", "3.00", "10.00", "70", "0")), 1);

		assertThat(servicio.ofertas(USUARIO, filtro().build()).ofertas()).hasSize(2);
		assertThat(servicio.ofertas(USUARIO, filtro().unaPorJuego(false).pagina(1).build()).ofertas()).hasSize(3);
	}

	@Test
	void sinCabeceraDeTotalSuponeQueHayMasSiLaPaginaVieneLlena() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(
			oferta("a", "1", "A", "1", "1.00", "2.00", "50", "0"),
			oferta("b", "2", "B", "1", "1.00", "2.00", "50", "0")), 0);

		assertThat(servicio.ofertas(USUARIO, filtro().tamanio(2).build()).hayMas()).isTrue();
		assertThat(servicio.ofertas(USUARIO, filtro().tamanio(3).build()).hayMas()).isFalse();
	}

	@Test
	void hayMasEsFalsoEnLaUltimaPaginaYEnUnaListaDeUnaPagina() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(), 1);
		assertThat(servicio.ofertas(USUARIO, filtro().pagina(0).build()).hayMas()).isFalse();

		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(), 3);
		assertThat(servicio.ofertas(USUARIO, filtro().pagina(1).build()).hayMas()).isTrue();
		assertThat(servicio.ofertas(USUARIO, filtro().pagina(2).build()).hayMas()).isFalse();
	}

	// ------------------------------------------------------------------ filtros -> CheapShark

	@Test
	void traduceLosFiltrosALosParametrosDeCheapShark() {
		servicio.ofertas(USUARIO, filtro().titulo("  Witcher ").precioMin("2.50").precioMax("9.99").soloEnOferta(true)
			.metacriticMin(80).orden("mayor_precio").pagina(2).tamanio(30).build());

		Map<String, String> p = cheapShark.peticiones.get(0);
		assertThat(p.get("title")).isEqualTo("Witcher");
		assertThat(p.get("lowerPrice")).isEqualTo("2");
		assertThat(p.get("upperPrice")).isEqualTo("10");
		assertThat(p.get("onSale")).isEqualTo("1");
		assertThat(p.get("metacritic")).isEqualTo("80");
		assertThat(p.get("sortBy")).isEqualTo("Price");
		assertThat(p.get("desc")).isEqualTo("1");
		assertThat(p.get("pageNumber")).isEqualTo("2");
		assertThat(p.get("pageSize")).isEqualTo("30");
	}

	@Test
	void sinFiltrosSoloSeEnvianPaginaYOrden() {
		servicio.ofertas(USUARIO, filtro().build());

		Map<String, String> p = cheapShark.peticiones.get(0);
		assertThat(p.keySet().toString()).isEqualTo("[pageNumber, pageSize, sortBy, desc]");
		assertThat(p.get("sortBy")).isEqualTo("DealRating");
		assertThat(p.get("desc")).isEqualTo("0");
	}

	@Test
	void soloGratisPideUnPrecioMaximoDeCero() {
		servicio.ofertas(USUARIO, filtro().soloGratis(true).precioMax("20").build());

		assertThat(cheapShark.peticiones.get(0).get("upperPrice")).isEqualTo("0");
	}

	@Test
	void usaLasTiendasFavoritasSoloSiNoSePidenTiendasConcretas() {
		tiendasFavoritas.addAll(List.of("7", "1"));

		servicio.ofertas(USUARIO, filtro().soloFavoritas(true).build());
		servicio.ofertas(USUARIO, filtro().soloFavoritas(true).tiendas("2, 3").build());

		assertThat(cheapShark.peticiones.get(0).get("storeID")).isEqualTo("1,7");
		assertThat(cheapShark.peticiones.get(1).get("storeID")).isEqualTo("2,3");
	}

	@Test
	void sinTiendasFavoritasNoFiltraPorTienda() {
		servicio.ofertas(USUARIO, filtro().soloFavoritas(true).build());

		assertThat(cheapShark.peticiones.get(0).containsKey("storeID")).isFalse();
	}

	@Test
	void ajustaLosPreciosConDecimalesQueCheapSharkNoEntiende() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(
			oferta("a", "1", "Entra", "1", "9.99", "20.00", "50", "0"),
			oferta("b", "2", "Se pasa", "1", "10.00", "20.00", "50", "0")), 1);

		PaginaOfertasRespuesta r = servicio.ofertas(USUARIO, filtro().precioMax("9.99").build());

		assertThat(cheapShark.peticiones.get(0).get("upperPrice")).isEqualTo("10");
		assertThat(r.ofertas()).hasSize(1);
		assertThat(r.ofertas().get(0).titulo()).isEqualTo("Entra");
	}

	@Test
	void soloGratisDescartaLoQueTengaPrecio() {
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(
			oferta("a", "1", "Gratis", "1", "0.00", "20.00", "100", "0"),
			oferta("b", "2", "Barato", "1", "0.49", "20.00", "98", "0")), 1);

		assertThat(servicio.ofertas(USUARIO, filtro().soloGratis(true).build()).ofertas()).hasSize(1);
	}

	@Test
	void soloEnOfertaDescartaLoQueNoLoEsta() {
		Map<String, Object> sinOferta = oferta("b", "2", "Sin oferta", "1", "20.00", "20.00", "0", "0");
		sinOferta.put("isOnSale", "0");
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(oferta("a", "1", "En oferta", "1", "10.00", "20.00", "50", "0"), sinOferta), 1);

		assertThat(servicio.ofertas(USUARIO, filtro().soloEnOferta(true).build()).ofertas()).hasSize(1);
	}

	@Test
	void rechazaFiltrosInvalidos() {
		assertValidacion(filtro().tamanio(61));
		assertValidacion(filtro().tamanio(0));
		assertValidacion(filtro().pagina(-1));
		assertValidacion(filtro().tiendas("1;2"));
		assertValidacion(filtro().orden("XX"));
		assertValidacion(filtro().precioMin("10").precioMax("5"));
		assertValidacion(filtro().precioMin("-1"));
		assertValidacion(filtro().metacriticMin(101));
		assertValidacion(filtro().titulo("x".repeat(101)));
		assertThat(cheapShark.peticiones).isEmpty();
	}

	// ------------------------------------------------------------------ caché y fallos del proveedor

	@Test
	void reutilizaLaRespuestaGuardadaDeCheapShark() {
		servicio.ofertas(USUARIO, filtro().build());
		servicio.ofertas(USUARIO, filtro().build());
		assertThat(cheapShark.peticiones).hasSize(1);

		servicio.ofertas(USUARIO, filtro().pagina(1).build());
		assertThat(cheapShark.peticiones).hasSize(2);
		assertThat(cheapShark.llamadasTiendas).isEqualTo(1);
	}

	@Test
	void siFallanLasTiendasLasOfertasSeSirvenSinNombreDeTienda() {
		cheapShark.tiendasFallan = true;
		cheapShark.pagina = new CheapSharkClient.PaginaCruda(List.of(oferta("a", "1", "A", "1", "1.00", "2.00", "50", "0")), 1);

		PaginaOfertasRespuesta r = servicio.ofertas(USUARIO, filtro().build());

		assertThat(r.ofertas()).hasSize(1);
		assertThat(r.ofertas().get(0).tiendaNombre()).isNull();
	}

	@Test
	void siFallaCheapSharkSePropagaElError() {
		cheapShark.ofertasFallan = true;

		assertThatThrownBy(() -> servicio.ofertas(USUARIO, filtro().build()))
			.isInstanceOfSatisfying(ApiException.class, e -> {
				assertThat(e.getCodigo()).isEqualTo("PROVEEDOR_NO_DISPONIBLE");
				assertThat(e.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY);
			});
	}

	// ------------------------------------------------------------------ ficha de juego y tiendas

	@Test
	void fichaDeJuegoConOfertasOrdenadasPorPrecio() {
		juegosEnDeseos.add("100");
		cheapShark.juego = juego();

		JuegoRespuesta j = servicio.juego(USUARIO, "100");

		assertThat(j.titulo()).isEqualTo("The Witcher");
		assertThat(j.thumbUrl()).isEqualTo("https://ejemplo.com/w.jpg");
		assertThat(j.minimoHistorico()).isEqualByComparingTo("4.99");
		assertThat(j.fechaMinimoHistorico()).isEqualTo(LocalDate.of(2016, 10, 10));
		assertThat(j.enDeseos()).isTrue();
		assertThat(j.ofertas()).hasSize(2);
		assertThat(j.ofertas().get(0).dealId()).isEqualTo("a");
		assertThat(j.ofertas().get(0).tiendaNombre()).isEqualTo("Steam");
		assertThat(j.ofertas().get(0).tiendaLogoUrl()).isEqualTo("https://www.cheapshark.com/img/stores/logos/0.png");
		assertThat(j.ofertas().get(0).precio()).isEqualByComparingTo("4.99");
		assertThat(j.ofertas().get(1).tiendaNombre()).isEqualTo("GOG");
		assertThat(j.ofertas().get(1).enlace()).isEqualTo("https://www.cheapshark.com/redirect?dealID=b");
	}

	@Test
	void fichaDeJuegoQueNoEstaEnLaListaDeDeseos() {
		cheapShark.juego = juego();

		assertThat(servicio.juego(USUARIO, "100").enDeseos()).isFalse();
	}

	@Test
	void juegoDesconocidoDaNoEncontrado() {
		cheapShark.juego = null;

		assertThatThrownBy(() -> servicio.juego(USUARIO, "999"))
			.isInstanceOfSatisfying(ApiException.class, e -> {
				assertThat(e.getCodigo()).isEqualTo("JUEGO_NO_ENCONTRADO");
				assertThat(e.getEstado()).isEqualTo(HttpStatus.NOT_FOUND);
			});
	}

	@Test
	void rechazaUnIdDeJuegoQueNoEsNumerico() {
		assertThatThrownBy(() -> servicio.juego(USUARIO, "abc"))
			.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("VALIDACION"));
		assertThat(cheapShark.llamadasJuego).isEqualTo(0);
	}

	@Test
	void tiendasSoloDevuelveLasActivasConImagenesAbsolutas() {
		List<TiendaRespuesta> tiendas = servicio.tiendas();

		assertThat(tiendas).hasSize(2);
		assertThat(tiendas.get(0).id()).isEqualTo("1");
		assertThat(tiendas.get(0).nombre()).isEqualTo("Steam");
		assertThat(tiendas.get(0).iconoUrl()).isEqualTo("https://www.cheapshark.com/img/stores/icons/0.png");
		assertThat(tiendas.get(1).nombre()).isEqualTo("GOG");
	}

	@Test
	void catalogoIncluyeTiendasInactivasParaResolverFavoritosGuardados() {
		List<TiendaRespuesta> tiendas = servicio.catalogoTiendas();

		assertThat(tiendas).anySatisfy(t -> {
			assertThat(t.id()).isEqualTo("11");
			assertThat(t.nombre()).isEqualTo("Humble Store");
			assertThat(t.activa()).isFalse();
		});
	}

	@Test
	void rutaAndroidTraduceQueryPageYSizeALosFiltrosDeCheapShark() {
		OfertaController controlador = new OfertaController(servicio);
		UsuarioAutenticado usuario = new UsuarioAutenticado(USUARIO, "jugador@correo.com");

		controlador.listar(usuario, null, "s", null, null, null, null, null, false, null, null, null, null, false, null,
			false, null, null, null, null, null, null, null, 0, 20, 0, 20, true);
		controlador.listar(usuario, null, "s", null, null, null, null, null, false, null, null, null, null, false, null,
			false, null, null, null, null, null, null, null, 0, 20, 2, 20, true);

		assertThat(cheapShark.peticiones).hasSize(2);
		assertThat(cheapShark.peticiones.get(0)).containsEntry("title", "s")
			.containsEntry("pageNumber", "0").containsEntry("pageSize", "20");
		assertThat(cheapShark.peticiones.get(1)).containsEntry("title", "s")
			.containsEntry("pageNumber", "2").containsEntry("pageSize", "20");
	}

	@Test
	void rutaAndroidTraduceMaxPriceCeroYOnSale() {
		OfertaController controlador = new OfertaController(servicio);
		UsuarioAutenticado usuario = new UsuarioAutenticado(USUARIO, "jugador@correo.com");

		controlador.listar(usuario, null, null, null, null, null, null, null, false, null, null, null,
			new BigDecimal("0.0"), false, null, true, true, null, null, null, null, null, null, 0, 40, 0, 40, true);

		assertThat(cheapShark.peticiones.get(0)).containsEntry("upperPrice", "0")
			.containsEntry("onSale", "1")
			.containsEntry("pageSize", "40");
	}

	@Test
	void rutaAndroidTraduceFreeOnly() {
		OfertaController controlador = new OfertaController(servicio);
		UsuarioAutenticado usuario = new UsuarioAutenticado(USUARIO, "jugador@correo.com");

		controlador.listar(usuario, null, null, null, null, null, null, null, false, null, null, null, null,
			false, true, false, null, null, null, null, null, null, null, 0, 20, 0, 20, true);

		assertThat(cheapShark.peticiones.get(0)).containsEntry("upperPrice", "0");
	}

	@Test
	void rutaAndroidTraduceAliasDeTiendasPrecioMinimoOrdenYMetacritic() {
		OfertaController controlador = new OfertaController(servicio);
		UsuarioAutenticado usuario = new UsuarioAutenticado(USUARIO, "jugador@correo.com");

		controlador.listar(usuario, null, null, "Witcher", null, "1,7", null, null, false, null,
			new BigDecimal("0.50"), null, new BigDecimal("20.00"), false, false, false, null, null, 80,
			null, null, "Price", true, 0, 40, 0, 40, true);

		assertThat(cheapShark.peticiones.get(0)).containsEntry("title", "Witcher")
			.containsEntry("storeID", "1,7")
			.containsEntry("lowerPrice", "0")
			.containsEntry("upperPrice", "20")
			.containsEntry("metacritic", "80")
			.containsEntry("sortBy", "Price")
			.containsEntry("desc", "1");
	}

	// ------------------------------------------------------------------ caché

	@Test
	void laCacheCaducaConElTiempo() {
		AtomicLong reloj = new AtomicLong(1_000);
		TtlCache<String> cache = new TtlCache<>(Duration.ofSeconds(10), 10, reloj::get);

		cache.guardar("k", "v");
		assertThat(cache.obtener("k").isPresent()).isTrue();

		reloj.addAndGet(9_999);
		assertThat(cache.obtener("k").isPresent()).isTrue();

		reloj.addAndGet(1);
		assertThat(cache.obtener("k").isPresent()).isFalse();
	}

	@Test
	void laCacheNoCreceSinLimite() {
		AtomicLong reloj = new AtomicLong(0);
		TtlCache<String> cache = new TtlCache<>(Duration.ofSeconds(10), 2, reloj::get);

		cache.guardar("a", "1");
		cache.guardar("b", "2");
		cache.guardar("c", "3");

		assertThat(cache.obtener("c").isPresent()).isTrue();
		assertThat(cache.obtener("a").isPresent()).isFalse();
	}

	// ------------------------------------------------------------------ ayudas

	private void assertValidacion(FiltroBuilder f) {
		assertThatThrownBy(() -> servicio.ofertas(USUARIO, f.build()))
			.isInstanceOfSatisfying(ApiException.class, e -> {
				assertThat(e.getCodigo()).isEqualTo("VALIDACION");
				assertThat(e.getEstado()).isEqualTo(HttpStatus.BAD_REQUEST);
			});
	}

	private static FiltroBuilder filtro() {
		return new FiltroBuilder();
	}

	/** Filtro sin nada activado; cada prueba cambia solo lo que le interesa. */
	private static final class FiltroBuilder {
		private String titulo;
		private String tiendas;
		private boolean soloFavoritas;
		private BigDecimal precioMin;
		private BigDecimal precioMax;
		private boolean soloGratis;
		private boolean soloEnOferta;
		private Integer metacriticMin;
		private String orden;
		private int pagina = 0;
		private int tamanio = 20;
		private boolean unaPorJuego = true;

		FiltroBuilder titulo(String v) { titulo = v; return this; }
		FiltroBuilder tiendas(String v) { tiendas = v; return this; }
		FiltroBuilder soloFavoritas(boolean v) { soloFavoritas = v; return this; }
		FiltroBuilder precioMin(String v) { precioMin = new BigDecimal(v); return this; }
		FiltroBuilder precioMax(String v) { precioMax = new BigDecimal(v); return this; }
		FiltroBuilder soloGratis(boolean v) { soloGratis = v; return this; }
		FiltroBuilder soloEnOferta(boolean v) { soloEnOferta = v; return this; }
		FiltroBuilder metacriticMin(int v) { metacriticMin = v; return this; }
		FiltroBuilder orden(String v) { orden = v; return this; }
		FiltroBuilder pagina(int v) { pagina = v; return this; }
		FiltroBuilder tamanio(int v) { tamanio = v; return this; }
		FiltroBuilder unaPorJuego(boolean v) { unaPorJuego = v; return this; }

		FiltroOfertas build() {
			return new FiltroOfertas(titulo, tiendas, soloFavoritas, precioMin, precioMax, soloGratis, soloEnOferta,
				metacriticMin, orden, pagina, tamanio, unaPorJuego);
		}
	}

	/** Oferta tal como la envía CheapShark: todos los valores son texto. */
	private static Map<String, Object> oferta(String dealId, String gameId, String titulo, String tiendaId, String precio,
			String normal, String descuento, String metacritic) {
		Map<String, Object> o = new LinkedHashMap<>();
		o.put("dealID", dealId);
		o.put("gameID", gameId);
		o.put("title", titulo);
		o.put("storeID", tiendaId);
		o.put("salePrice", precio);
		o.put("normalPrice", normal);
		o.put("isOnSale", "1");
		o.put("savings", descuento);
		o.put("metacriticScore", metacritic);
		o.put("thumb", "https://ejemplo.com/" + gameId + ".jpg");
		return o;
	}

	private static Map<String, Object> tienda(String id, String nombre, int activa) {
		Map<String, Object> t = new LinkedHashMap<>();
		t.put("storeID", id);
		t.put("storeName", nombre);
		t.put("isActive", activa);
		t.put("images", Map.of("banner", "/img/stores/banners/0.png", "logo", "/img/stores/logos/0.png",
			"icon", "/img/stores/icons/0.png"));
		return t;
	}

	private static Map<String, Object> juego() {
		Map<String, Object> j = new LinkedHashMap<>();
		j.put("info", Map.of("title", "The Witcher", "thumb", "https://ejemplo.com/w.jpg"));
		j.put("cheapestPriceEver", Map.of("price", "4.99", "date", 1476057600));
		j.put("deals", List.of(
			Map.of("storeID", "7", "dealID", "b", "price", "9.99", "retailPrice", "19.99", "savings", "50.0"),
			Map.of("storeID", "1", "dealID", "a", "price", "4.99", "retailPrice", "19.99", "savings", "75.0")));
		return j;
	}

	/** CheapShark de mentira: apunta las peticiones y devuelve lo que la prueba le haya dejado preparado. */
	private static final class ClienteFalso implements CheapSharkClient {
		final List<Map<String, String>> peticiones = new ArrayList<>();
		int llamadasTiendas;
		int llamadasJuego;
		boolean tiendasFallan;
		boolean ofertasFallan;
		PaginaCruda pagina = new PaginaCruda(List.of(), 1);
		Map<String, Object> juego;
		final List<Map<String, Object>> tiendas = List.of(tienda("1", "Steam", 1), tienda("7", "GOG", 1),
			tienda("2", "GamersGate", 0), tienda("11", "Humble Store", 0));

		@Override
		public PaginaCruda ofertas(Map<String, String> parametros) {
			if (ofertasFallan) {
				throw new ApiException(HttpStatus.BAD_GATEWAY, "PROVEEDOR_NO_DISPONIBLE", "no responde");
			}
			peticiones.add(new LinkedHashMap<>(parametros));
			return pagina;
		}

		@Override
		public Map<String, Object> juego(String gameId) {
			llamadasJuego++;
			return juego;
		}

		@Override
		public List<Map<String, Object>> tiendas() {
			llamadasTiendas++;
			if (tiendasFallan) {
				throw new ApiException(HttpStatus.BAD_GATEWAY, "PROVEEDOR_NO_DISPONIBLE", "no responde");
			}
			return tiendas;
		}
	}

	@FunctionalInterface
	private interface Respuesta {
		Object de(String metodo, Object[] argumentos);
	}

	@SuppressWarnings("unchecked")
	private static <T> T falso(Class<T> tipo, Respuesta respuesta) {
		return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] { tipo }, (proxy, metodo, argumentos) -> {
			if (metodo.getDeclaringClass() == Object.class) {
				return switch (metodo.getName()) {
					case "toString" -> "falso " + tipo.getSimpleName();
					case "hashCode" -> System.identityHashCode(proxy);
					default -> proxy == argumentos[0];
				};
			}
			return respuesta.de(metodo.getName(), argumentos == null ? new Object[0] : argumentos);
		});
	}
}
