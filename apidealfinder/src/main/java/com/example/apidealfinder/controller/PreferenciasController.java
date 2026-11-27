package com.example.apidealfinder.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.apidealfinder.dto.ActualizarPerfilRequest;
import com.example.apidealfinder.dto.UsuarioRespuesta;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/user/preferences")
@RequiredArgsConstructor
public class PreferenciasController {

	private final UsuarioService usuarios;

	@PutMapping
	public UsuarioRespuesta actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody ActualizarPerfilRequest r) {
		return usuarios.actualizar(usuario.id(), r);
	}
}
