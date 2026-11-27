package com.example.apidealfinder.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.apidealfinder.dto.DeseoRequest;
import com.example.apidealfinder.dto.DeseoRespuesta;
import com.example.apidealfinder.dto.DeseoToggleRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Deseo;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeseoService {

	private final DeseoRepository deseos;
	private final UsuarioRepository usuarios;

	@Transactional(readOnly = true)
	public List<DeseoRespuesta> listar(Long usuarioId) {
		return deseos.findByUsuarioIdOrderByFechaAltaDesc(usuarioId).stream().map(DeseoRespuesta::de).toList();
	}

	@Transactional
	public DeseoRespuesta anadir(Long usuarioId, DeseoRequest r) {
		if (deseos.existsByUsuarioIdAndGameId(usuarioId, r.gameId())) {
			throw new ApiException(HttpStatus.CONFLICT, "DESEO_DUPLICADO", "Ese juego ya está en la lista de deseos");
		}
		Deseo d = new Deseo();
		d.setUsuario(usuarios.getReferenceById(usuarioId));
		d.setGameId(r.gameId());
		d.setTitulo(r.titulo());
		d.setThumbUrl(r.thumbUrl());
		d.setPrecioReferencia(r.precioReferencia());
		return DeseoRespuesta.de(deseos.save(d));
	}

	@Transactional
	public DeseoToggleRespuesta alternar(Long usuarioId, DeseoRequest r) {
		Optional<Deseo> existente = deseos.findByUsuarioIdAndGameId(usuarioId, r.gameId());
		if (existente.isPresent()) {
			deseos.delete(existente.get());
			deseos.flush();
			if (deseos.existsByUsuarioIdAndGameId(usuarioId, r.gameId())) {
				throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "DESEO_NO_ELIMINADO",
					"No se pudo eliminar el juego de la lista de deseos");
			}
			return new DeseoToggleRespuesta(r.gameId(), false);
		}
		Deseo d = new Deseo();
		d.setUsuario(usuarios.getReferenceById(usuarioId));
		d.setGameId(r.gameId());
		d.setTitulo(r.titulo());
		d.setThumbUrl(r.thumbUrl());
		d.setPrecioReferencia(r.precioReferencia());
		deseos.save(d);
		return new DeseoToggleRespuesta(r.gameId(), true);
	}

	/** Quita un juego por su identificador de CheapShark, que es el que conoce la aplicación en Detalles y en la lista. */
	@Transactional
	public void quitarPorJuego(Long usuarioId, String gameId) {
		Deseo d = deseos.findByUsuarioIdAndGameId(usuarioId, gameId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DESEO_NO_ENCONTRADO", "El juego no está en la lista"));
		deseos.delete(d);
		deseos.flush();
	}

	@Transactional
	public void quitar(Long usuarioId, Long id) {
		Deseo d = deseos.findByIdAndUsuarioId(id, usuarioId)
			.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DESEO_NO_ENCONTRADO", "El juego no está en la lista"));
		deseos.delete(d);
	}
}
