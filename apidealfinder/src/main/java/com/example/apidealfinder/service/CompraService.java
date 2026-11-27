package com.example.apidealfinder.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.apidealfinder.dto.CompraRequest;
import com.example.apidealfinder.dto.CompraRespuesta;
import com.example.apidealfinder.dto.CompraResultado;
import com.example.apidealfinder.dto.GastoMes;
import com.example.apidealfinder.dto.PresupuestoRespuesta;
import com.example.apidealfinder.dto.ResumenGasto;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Compra;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.CompraRepository;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CompraService {

	private final CompraRepository compras;
	private final DeseoRepository deseos;
	private final UsuarioRepository usuarios;
	private final PresupuestoService presupuestos;

	/**
	 * Marcar como comprado (CU-08): registra la compra, retira el juego de la lista de deseos y devuelve el
	 * presupuesto con el saldo actualizado. Si el precio supera el saldo, hace falta confirmarExceso.
	 */
	@Transactional
	public CompraResultado registrar(Long usuarioId, CompraRequest r) {
		LocalDate hoy = LocalDate.now(PresupuestoService.ZONA);
		Optional<PresupuestoRespuesta> antes = presupuestos.vigente(usuarioId, hoy);
		if (antes.isPresent() && !r.confirmarExceso() && r.precio().compareTo(antes.get().saldo()) > 0) {
			throw new ApiException(HttpStatus.CONFLICT, "EXCEDE_PRESUPUESTO",
				"El precio (" + r.precio() + ") supera el saldo disponible (" + antes.get().saldo() + ")");
		}
		Usuario usuario = usuarios.getReferenceById(usuarioId);
		Compra c = new Compra();
		c.setUsuario(usuario);
		c.setGameId(r.gameId());
		c.setTitulo(r.titulo());
		c.setTiendaId(r.tiendaId());
		c.setPrecio(r.precio());
		c.setMoneda(r.moneda() != null ? r.moneda() : usuario.getMoneda());
		c.setFecha(LocalDateTime.now(PresupuestoService.ZONA));
		compras.save(c);
		deseos.findByUsuarioIdAndGameId(usuarioId, r.gameId()).ifPresent(d -> {
			deseos.delete(d);
			deseos.flush();
		});

		Optional<PresupuestoRespuesta> despues = presupuestos.vigente(usuarioId, hoy);
		return new CompraResultado(CompraRespuesta.de(c), despues.orElse(null), despues.isEmpty());
	}

	@Transactional(readOnly = true)
	public List<CompraRespuesta> recientes(Long usuarioId, int limite) {
		int n = Math.max(1, Math.min(limite, 50));
		return compras.findByUsuarioIdOrderByFechaDesc(usuarioId, PageRequest.of(0, n)).stream()
			.map(CompraRespuesta::de).toList();
	}

	@Transactional(readOnly = true)
	public ResumenGasto resumen(Long usuarioId, int anio) {
		LocalDateTime desde = LocalDate.of(anio, 1, 1).atStartOfDay();
		LocalDateTime hasta = desde.plusYears(1);
		Map<Integer, BigDecimal> porMes = new HashMap<>();
		compras.findByUsuarioIdAndFechaGreaterThanEqualAndFechaLessThan(usuarioId, desde, hasta)
			.forEach(c -> porMes.merge(c.getFecha().getMonthValue(), c.getPrecio(), BigDecimal::add));
		List<GastoMes> meses = IntStream.rangeClosed(1, 12)
			.mapToObj(m -> new GastoMes(m, porMes.getOrDefault(m, BigDecimal.ZERO))).toList();
		BigDecimal total = meses.stream().map(GastoMes::total).reduce(BigDecimal.ZERO, BigDecimal::add);
		return new ResumenGasto(anio, total, meses);
	}
}
