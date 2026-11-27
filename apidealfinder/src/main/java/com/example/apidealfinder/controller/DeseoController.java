package com.example.apidealfinder.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.apidealfinder.dto.DeseoRequest;
import com.example.apidealfinder.dto.DeseoRespuesta;
import com.example.apidealfinder.dto.DeseoToggleRespuesta;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.DeseoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class DeseoController {

	private final DeseoService deseos;

	@GetMapping({"/deseos", "/api/wishlist"})
	public List<DeseoRespuesta> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return deseos.listar(usuario.id());
	}

	@PostMapping("/deseos")
	@ResponseStatus(HttpStatus.CREATED)
	public DeseoRespuesta anadir(@AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody DeseoRequest r) {
		return deseos.anadir(usuario.id(), r);
	}

	@PostMapping("/api/wishlist/toggle")
	public DeseoToggleRespuesta alternar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody DeseoRequest r) {
		return deseos.alternar(usuario.id(), r);
	}

	/** Quita un juego de la lista por su gameId de CheapShark (sin necesidad de conocer el id de la fila). */
	@DeleteMapping("/deseos/juego/{gameId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void quitarPorJuego(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@PathVariable("gameId") String gameId) {
		deseos.quitarPorJuego(usuario.id(), gameId);
	}

	@DeleteMapping("/deseos/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void quitar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable("id") Long id) {
		deseos.quitar(usuario.id(), id);
	}
}
