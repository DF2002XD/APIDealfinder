package com.example.apidealfinder.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.apidealfinder.dto.ActualizarPresupuestoRequest;
import com.example.apidealfinder.dto.PresupuestoRequest;
import com.example.apidealfinder.dto.PresupuestoRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Compra;
import com.example.apidealfinder.model.Periodo;
import com.example.apidealfinder.model.Presupuesto;
import com.example.apidealfinder.repository.CompraRepository;
import com.example.apidealfinder.repository.PresupuestoRepository;
import com.example.apidealfinder.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PresupuestoService {

	public static final ZoneId ZONA = ZoneId.of("Europe/Madrid");

	private final PresupuestoRepository presupuestos;
	private final CompraRepository compras;
	private final UsuarioRepository usuarios;

	@Transactional(readOnly = true)
	public List<PresupuestoRespuesta> listar(Long usuarioId) {
		return presupuestos.findByUsuarioIdOrderByAnioDescMesDesc(usuarioId).stream()
			.map(p -> respuesta(p, usuarioId, false)).toList();
	}

	@Transactional(readOnly = true)
	public PresupuestoRespuesta actual(Long usuarioId) {
		return vigente(usuarioId, LocalDate.now(ZONA)).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
			"SIN_PRESUPUESTO", "No hay presupuesto definido para el periodo actual"));
	}

	/**
	 * Presupuesto que se aplica hoy: el mensual del mes en curso; si no hay, el último mensual anterior marcado como
	 * «repetir»; y si tampoco, el anual del año en curso.
	 */
	@Transactional(readOnly = true)
	public Optional<PresupuestoRespuesta> vigente(Long usuarioId, LocalDate hoy) {
		int anio = hoy.getYear();
		int mes = hoy.getMonthValue();
		Optional<Presupuesto> exacto = presupuestos.findByUsuarioIdAndPeriodoAndAnioAndMes(usuarioId, Periodo.MENSUAL, anio, mes);
		if (exacto.isPresent()) {
			return exacto.map(p -> respuesta(p, usuarioId, false));
		}
		Optional<Presupuesto> anterior = presupuestos.findByUsuarioIdAndPeriodoAndRepetirTrue(usuarioId, Periodo.MENSUAL).stream()
			.filter(p -> p.getAnio() * 12 + p.getMes() < anio * 12 + mes)
			.max(Comparator.comparingInt(p -> p.getAnio() * 12 + p.getMes()));
		if (anterior.isPresent()) {
			Presupuesto p = anterior.get();
			return Optional.of(construir(p.getId(), Periodo.MENSUAL, anio, mes, p.getImporte(), p.isRepetir(), usuarioId, true));
		}
		return presupuestos.findByUsuarioIdAndPeriodoAndAnioAndMes(usuarioId, Periodo.ANUAL, anio, 0)
			.map(p -> respuesta(p, usuarioId, false));
	}

	@Transactional
	public PresupuestoRespuesta crear(Long usuarioId, PresupuestoRequest r) {
		int mes = 0;
		if (r.periodo() == Periodo.MENSUAL) {
			if (r.mes() == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "MES_REQUERIDO", "El presupuesto mensual necesita un mes (1 a 12)");
			}
			mes = r.mes();
		}
		if (presupuestos.findByUsuarioIdAndPeriodoAndAnioAndMes(usuarioId, r.periodo(), r.anio(), mes).isPresent()) {
			throw new ApiException(HttpStatus.CONFLICT, "PRESUPUESTO_DUPLICADO", "Ya existe un presupuesto para ese periodo");
		}
		Presupuesto p = new Presupuesto();
		p.setUsuario(usuarios.getReferenceById(usuarioId));
		p.setPeriodo(r.periodo());
		p.setAnio(r.anio());
		p.setMes(mes);
		p.setImporte(r.importe());
		p.setRepetir(r.repetir());
		presupuestos.save(p);
		return respuesta(p, usuarioId, false);
	}

	/**
	 * El nuevo importe debe ser mayor que lo ya gastado en el periodo.
	 * <p>
	 * Si el presupuesto que se ve hoy es heredado de un mes anterior (GET /presupuestos/actual devuelve
	 * heredado = true con el id del original), editarlo crea el presupuesto de este mes. Así el importe se comprueba
	 * contra el gasto de este mes y el mes original no cambia.
	 */
	@Transactional
	public PresupuestoRespuesta editar(Long usuarioId, Long id, ActualizarPresupuestoRequest r) {
		Presupuesto p = buscar(usuarioId, id);
		LocalDate hoy = LocalDate.now(ZONA);
		if (esHeredadoEn(usuarioId, p, hoy)) {
			comprobarImporte(r.importe(), gastado(usuarioId, Periodo.MENSUAL, hoy.getYear(), hoy.getMonthValue()));
			Presupuesto delMes = new Presupuesto();
			delMes.setUsuario(usuarios.getReferenceById(usuarioId));
			delMes.setPeriodo(Periodo.MENSUAL);
			delMes.setAnio(hoy.getYear());
			delMes.setMes(hoy.getMonthValue());
			delMes.setImporte(r.importe());
			delMes.setRepetir(r.repetir());
			presupuestos.save(delMes);
			return respuesta(delMes, usuarioId, false);
		}
		comprobarImporte(r.importe(), gastado(usuarioId, p.getPeriodo(), p.getAnio(), p.getMes()));
		p.setImporte(r.importe());
		p.setRepetir(r.repetir());
		return respuesta(p, usuarioId, false);
	}

	/** Cierto si el presupuesto vigente en esa fecha es una copia heredada de p. */
	private boolean esHeredadoEn(Long usuarioId, Presupuesto p, LocalDate fecha) {
		return vigente(usuarioId, fecha).filter(v -> v.heredado() && v.id().equals(p.getId())).isPresent();
	}

	private static void comprobarImporte(BigDecimal importe, BigDecimal gastado) {
		if (importe.compareTo(gastado) <= 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "IMPORTE_MENOR_GASTADO",
				"El importe debe ser mayor que lo ya gastado (" + gastado + ")");
		}
	}

	@Transactional
	public void eliminar(Long usuarioId, Long id) {
		presupuestos.delete(buscar(usuarioId, id));
	}

	/** Suma de las compras del periodo. */
	@Transactional(readOnly = true)
	public BigDecimal gastado(Long usuarioId, Periodo periodo, int anio, int mes) {
		LocalDate inicio = periodo == Periodo.MENSUAL ? LocalDate.of(anio, mes, 1) : LocalDate.of(anio, 1, 1);
		LocalDate fin = periodo == Periodo.MENSUAL ? inicio.plusMonths(1) : inicio.plusYears(1);
		LocalDateTime desde = inicio.atStartOfDay();
		LocalDateTime hasta = fin.atStartOfDay();
		return compras.findByUsuarioIdAndFechaGreaterThanEqualAndFechaLessThan(usuarioId, desde, hasta).stream()
			.map(Compra::getPrecio).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private Presupuesto buscar(Long usuarioId, Long id) {
		return presupuestos.findByIdAndUsuarioId(id, usuarioId).orElseThrow(() -> new ApiException(
			HttpStatus.NOT_FOUND, "PRESUPUESTO_NO_ENCONTRADO", "El presupuesto no existe"));
	}

	private PresupuestoRespuesta respuesta(Presupuesto p, Long usuarioId, boolean heredado) {
		return construir(p.getId(), p.getPeriodo(), p.getAnio(), p.getMes(), p.getImporte(), p.isRepetir(), usuarioId, heredado);
	}

	private PresupuestoRespuesta construir(Long id, Periodo periodo, int anio, int mes, BigDecimal importe,
			boolean repetir, Long usuarioId, boolean heredado) {
		BigDecimal gastado = gastado(usuarioId, periodo, anio, mes);
		return new PresupuestoRespuesta(id, periodo, anio, mes, importe, gastado, importe.subtract(gastado), repetir, heredado);
	}
}
