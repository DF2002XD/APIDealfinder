package com.example.apidealfinder.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.apidealfinder.dto.ActualizarPresupuestoRequest;
import com.example.apidealfinder.dto.PresupuestoRequest;
import com.example.apidealfinder.dto.PresupuestoRespuesta;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.PresupuestoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/presupuestos")
@RequiredArgsConstructor
public class PresupuestoController {

	private final PresupuestoService presupuestos;

	@GetMapping
	public List<PresupuestoRespuesta> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return presupuestos.listar(usuario.id());
	}

	/** Presupuesto que se aplica hoy. 404 con código SIN_PRESUPUESTO si no hay ninguno (pantalla de presupuesto vacío). */
	@GetMapping("/actual")
	public PresupuestoRespuesta actual(@AuthenticationPrincipal UsuarioAutenticado usuario) {
		return presupuestos.actual(usuario.id());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public PresupuestoRespuesta crear(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody PresupuestoRequest r) {
		return presupuestos.crear(usuario.id(), r);
	}

	@PutMapping("/{id}")
	public PresupuestoRespuesta editar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@PathVariable("id") Long id, @Valid @RequestBody ActualizarPresupuestoRequest r) {
		return presupuestos.editar(usuario.id(), id, r);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable("id") Long id) {
		presupuestos.eliminar(usuario.id(), id);
	}
}
