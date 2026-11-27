package com.example.apidealfinder.service;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.apidealfinder.dto.ActualizarPerfilRequest;
import com.example.apidealfinder.dto.CambiarContrasenaRequest;
import com.example.apidealfinder.dto.PresupuestoRespuesta;
import com.example.apidealfinder.dto.TiendaRespuesta;
import com.example.apidealfinder.dto.UsuarioRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.TiendaFavorita;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.CompraRepository;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.PresupuestoRepository;
import com.example.apidealfinder.repository.SesionRepository;
import com.example.apidealfinder.repository.TiendaFavoritaRepository;
import com.example.apidealfinder.repository.TokenRecuperacionRepository;
import com.example.apidealfinder.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioService {

	private final UsuarioRepository usuarios;
	private final SesionRepository sesiones;
	private final TokenRecuperacionRepository recuperaciones;
	private final PresupuestoRepository presupuestos;
	private final DeseoRepository deseos;
	private final CompraRepository compras;
	private final TiendaFavoritaRepository tiendas;
	private final OfertaService ofertas;
	private final PresupuestoService presupuestoService;
	private final PasswordEncoder codificador;

	@Transactional(readOnly = true)
	public UsuarioRespuesta obtener(Long id) {
		return respuesta(buscar(id), tiendasFavoritas(id));
	}

	@Transactional
	public UsuarioRespuesta actualizar(Long id, ActualizarPerfilRequest r) {
		Usuario u = buscar(id);
		if (r.correo() != null) {
			String nuevo = r.correo().trim().toLowerCase(Locale.ROOT);
			if (!nuevo.equals(u.getCorreo())) {
				if (usuarios.existsByCorreo(nuevo)) {
					throw new ApiException(HttpStatus.CONFLICT, "CORREO_EN_USO", "Ya existe una cuenta con ese correo");
				}
				u.setCorreo(nuevo);
			}
		}
		if (r.moneda() != null) {
			u.setMoneda(r.moneda());
		}
		if (r.avisosOfertas() != null) {
			u.setAvisosOfertas(r.avisosOfertas());
		}
		if (r.tiendasPreferidas() != null) {
			guardarTiendasFavoritas(id, resolverTiendaIds(r.tiendasPreferidas()));
		}
		return respuesta(u, tiendasFavoritas(id));
	}

	@Transactional
	public void cambiarContrasena(Long id, CambiarContrasenaRequest r) {
		Usuario u = buscar(id);
		if (!codificador.matches(r.actual(), u.getHashContrasena())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "CONTRASENA_ACTUAL_INCORRECTA", "La contraseña actual no es correcta");
		}
		u.setHashContrasena(codificador.encode(r.nueva()));
		sesiones.revocarTodas(id);
	}

	/** Derecho de supresión (RGPD): se borra la cuenta y todos sus datos. */
	@Transactional
	public void eliminarCuenta(Long id) {
		Usuario u = buscar(id);
		sesiones.deleteByUsuarioId(id);
		recuperaciones.deleteByUsuarioId(id);
		compras.deleteByUsuarioId(id);
		deseos.deleteByUsuarioId(id);
		presupuestos.deleteByUsuarioId(id);
		tiendas.deleteByIdUsuarioId(id);
		usuarios.delete(u);
	}

	@Transactional(readOnly = true)
	public List<String> tiendasFavoritas(Long id) {
		return tiendas.findByIdUsuarioId(id).stream().map(t -> t.getId().getTiendaId()).sorted().toList();
	}

	@Transactional
	public List<String> guardarTiendasFavoritas(Long id, List<String> pedidas) {
		Usuario u = buscar(id);
		Set<String> nuevas = new LinkedHashSet<>(pedidas);
		List<TiendaFavorita> actuales = tiendas.findByIdUsuarioId(id);
		Set<String> existentes = actuales.stream().map(t -> t.getId().getTiendaId()).collect(Collectors.toSet());
		actuales.stream().filter(t -> !nuevas.contains(t.getId().getTiendaId())).forEach(tiendas::delete);
		nuevas.stream().filter(t -> !existentes.contains(t)).forEach(t -> tiendas.save(new TiendaFavorita(u, t)));
		return nuevas.stream().sorted().toList();
	}

	private UsuarioRespuesta respuesta(Usuario usuario, List<String> tiendaIds) {
		List<String> nombres = List.of();
		if (!tiendaIds.isEmpty()) {
			Map<String, String> nombresPorId = ofertas.catalogoTiendas().stream()
				.collect(Collectors.toMap(TiendaRespuesta::id, TiendaRespuesta::nombre, (primero, ignorado) -> primero));
			nombres = tiendaIds.stream().map(id -> {
				String nombre = nombresPorId.get(id);
				if (nombre == null) {
					throw new ApiException(HttpStatus.BAD_GATEWAY, "TIENDA_NO_DISPONIBLE",
						"No se pudo resolver el nombre de la tienda " + id);
				}
				return nombre;
			}).toList();
		}
		PresupuestoRespuesta presupuesto = presupuestoService
			.vigente(usuario.getId(), LocalDate.now(PresupuestoService.ZONA)).orElse(null);
		return UsuarioRespuesta.de(usuario, nombres, presupuesto);
	}

	private List<String> resolverTiendaIds(List<String> tiendasPreferidas) {
		List<TiendaRespuesta> catalogo = ofertas.catalogoTiendas();
		Map<String, String> idsPorNombre = catalogo.stream()
			.collect(Collectors.toMap(t -> normalizar(t.nombre()), TiendaRespuesta::id, (primero, ignorado) -> primero));
		Set<String> ids = catalogo.stream().map(TiendaRespuesta::id).collect(Collectors.toSet());
		return tiendasPreferidas.stream().map(String::trim).map(tienda -> {
			String id = ids.contains(tienda) ? tienda : idsPorNombre.get(normalizar(tienda));
			if (id == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "TIENDA_DESCONOCIDA",
					"No se reconoce la tienda favorita: " + tienda);
			}
			return id;
		}).distinct().sorted().toList();
	}

	private static String normalizar(String nombre) {
		return nombre.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	private Usuario buscar(Long id) {
		return usuarios.findById(id)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USUARIO_NO_ENCONTRADO", "La cuenta no existe"));
	}
}
