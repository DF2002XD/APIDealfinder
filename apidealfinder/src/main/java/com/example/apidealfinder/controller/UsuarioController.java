package com.example.apidealfinder.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.example.apidealfinder.dto.ActualizarPerfilRequest;
import com.example.apidealfinder.dto.CambiarContrasenaRequest;
import com.example.apidealfinder.dto.TiendasRequest;
import com.example.apidealfinder.dto.UsuarioRespuesta;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.UsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping({"/usuarios/me", "/api/user/profile"})
@RequiredArgsConstructor
public class UsuarioController {

	private final UsuarioService usuarios;

	@GetMapping
	public UsuarioRespuesta perfil(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return usuarios.obtener(usuario.id());
	}

	@PutMapping
	public UsuarioRespuesta actualizar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody ActualizarPerfilRequest r) {
		return usuarios.actualizar(usuario.id(), r);
	}

	@PutMapping("/contrasena")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cambiarContrasena(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody CambiarContrasenaRequest r) {
		usuarios.cambiarContrasena(usuario.id(), r);
	}

	@DeleteMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminarCuenta(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		usuarios.eliminarCuenta(usuario.id());
	}

	@GetMapping("/tiendas")
	public List<String> tiendas(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return usuarios.tiendasFavoritas(usuario.id());
	}

	@PutMapping("/tiendas")
	public List<String> guardarTiendas(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody TiendasRequest r) {
		return usuarios.guardarTiendasFavoritas(usuario.id(), r.tiendaIds());
	}
}
