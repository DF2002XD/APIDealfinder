package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.apidealfinder.dto.ActualizarPresupuestoRequest;
import com.example.apidealfinder.dto.PresupuestoRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Compra;
import com.example.apidealfinder.model.Periodo;
import com.example.apidealfinder.model.Presupuesto;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.CompraRepository;
import com.example.apidealfinder.repository.PresupuestoRepository;
import com.example.apidealfinder.repository.UsuarioRepository;
import com.example.apidealfinder.service.PresupuestoService;

/**
 * Edición de presupuestos. No necesita base de datos: los repositorios son falsos y guardan todo en listas.
 */
class PresupuestoServiceTest {

	private static final Long USUARIO = 7L;

	private final LocalDate hoy = LocalDate.now(PresupuestoService.ZONA);
	private final LocalDate mesAnterior = hoy.minusMonths(1);

	private final List<Presupuesto> existentes = new ArrayList<>();
	private final List<Presupuesto> guardados = new ArrayList<>();
	private final List<Compra> compras = new ArrayList<>();

	private PresupuestoService servicio;

	@BeforeEach
	void preparar() {
		PresupuestoRepository presupuestos = falso(PresupuestoRepository.class, (metodo, a) -> switch (metodo) {
			case "findByIdAndUsuarioId" -> existentes.stream().filter(p -> p.getId().equals(a[0])).findFirst();
			case "findByUsuarioIdAndPeriodoAndAnioAndMes" -> existentes.stream()
				.filter(p -> p.getPeriodo() == a[1] && p.getAnio() == (int) a[2] && p.getMes() == (int) a[3])
				.findFirst();
			case "findByUsuarioIdAndPeriodoAndRepetirTrue" -> existentes.stream()
				.filter(p -> p.getPeriodo() == a[1] && p.isRepetir()).toList();
			case "save" -> {
				guardados.add((Presupuesto) a[0]);
				yield a[0];
			}
			default -> throw new UnsupportedOperationException(metodo);
		});
		CompraRepository repositorioCompras = falso(CompraRepository.class, (metodo, a) -> {
			if (!metodo.equals("findByUsuarioIdAndFechaGreaterThanEqualAndFechaLessThan")) {
				throw new UnsupportedOperationException(metodo);
			}
			LocalDateTime desde = (LocalDateTime) a[1];
			LocalDateTime hasta = (LocalDateTime) a[2];
			return compras.stream().filter(c -> !c.getFecha().isBefore(desde) && c.getFecha().isBefore(hasta)).toList();
		});
		UsuarioRepository usuarios = falso(UsuarioRepository.class, (metodo, a) -> new Usuario());
		servicio = new PresupuestoService(presupuestos, repositorioCompras, usuarios);
	}

	@Test
	void editarUnPresupuestoHeredadoCreaElDeEsteMesYNoTocaElOriginal() {
		Presupuesto original = presupuesto(5L, mesAnterior, "80.00", true);
		existentes.add(original);
		compras.add(compra(mesAnterior, "10.00"));
		compras.add(compra(hoy, "30.00"));

		PresupuestoRespuesta respuesta = servicio.editar(USUARIO, 5L, new ActualizarPresupuestoRequest(new BigDecimal("100.00"), false));

		assertThat(original.getImporte()).isEqualByComparingTo("80.00");
		assertThat(original.isRepetir()).isTrue();
		assertThat(guardados).hasSize(1);
		Presupuesto nuevo = guardados.get(0);
		assertThat(nuevo.getPeriodo()).isEqualTo(Periodo.MENSUAL);
		assertThat(nuevo.getAnio()).isEqualTo(hoy.getYear());
		assertThat(nuevo.getMes()).isEqualTo(hoy.getMonthValue());
		assertThat(nuevo.getImporte()).isEqualByComparingTo("100.00");
		assertThat(nuevo.isRepetir()).isFalse();
		assertThat(respuesta.heredado()).isFalse();
		assertThat(respuesta.mes()).isEqualTo(hoy.getMonthValue());
		assertThat(respuesta.gastado()).isEqualByComparingTo("30.00");
		assertThat(respuesta.saldo()).isEqualByComparingTo("70.00");
	}

	@Test
	void alEditarUnHeredadoElImporteSeComparaConElGastoDeEsteMes() {
		Presupuesto original = presupuesto(5L, mesAnterior, "80.00", true);
		existentes.add(original);
		compras.add(compra(mesAnterior, "10.00"));
		compras.add(compra(hoy, "90.00"));

		// 85 supera lo gastado el mes pasado (10) pero no lo gastado este mes (90)
		assertThatThrownBy(() -> servicio.editar(USUARIO, 5L, new ActualizarPresupuestoRequest(new BigDecimal("85.00"), true)))
			.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("IMPORTE_MENOR_GASTADO"));

		assertThat(guardados).isEmpty();
		assertThat(original.getImporte()).isEqualByComparingTo("80.00");
	}

	@Test
	void editarElPresupuestoDelMesEnCursoLoModificaEnSuSitio() {
		Presupuesto delMes = presupuesto(9L, hoy, "80.00", true);
		existentes.add(delMes);
		compras.add(compra(hoy, "20.00"));

		PresupuestoRespuesta respuesta = servicio.editar(USUARIO, 9L, new ActualizarPresupuestoRequest(new BigDecimal("120.00"), false));

		assertThat(guardados).isEmpty();
		assertThat(delMes.getImporte()).isEqualByComparingTo("120.00");
		assertThat(delMes.isRepetir()).isFalse();
		assertThat(respuesta.id()).isEqualTo(9L);
		assertThat(respuesta.saldo()).isEqualByComparingTo("100.00");
	}

	@Test
	void unImporteIgualAlGastadoSeRechazaEnUnPresupuestoNormal() {
		existentes.add(presupuesto(9L, hoy, "80.00", true));
		compras.add(compra(hoy, "50.00"));

		assertThatThrownBy(() -> servicio.editar(USUARIO, 9L, new ActualizarPresupuestoRequest(new BigDecimal("50.00"), true)))
			.isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getCodigo()).isEqualTo("IMPORTE_MENOR_GASTADO"));
	}

	private static Presupuesto presupuesto(Long id, LocalDate mes, String importe, boolean repetir) {
		Presupuesto p = new Presupuesto();
		p.setId(id);
		p.setPeriodo(Periodo.MENSUAL);
		p.setAnio(mes.getYear());
		p.setMes(mes.getMonthValue());
		p.setImporte(new BigDecimal(importe));
		p.setRepetir(repetir);
		return p;
	}

	/** Compra hecha el primer día del mes de la fecha dada, a media mañana, para no rozar los límites del mes. */
	private static Compra compra(LocalDate delMes, String precio) {
		Compra c = new Compra();
		c.setPrecio(new BigDecimal(precio));
		c.setFecha(delMes.withDayOfMonth(1).atTime(10, 0));
		return c;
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
