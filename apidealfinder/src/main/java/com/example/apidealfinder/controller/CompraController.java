package com.example.apidealfinder.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.example.apidealfinder.dto.CompraRequest;
import com.example.apidealfinder.dto.CompraRespuesta;
import com.example.apidealfinder.dto.CompraResultado;
import com.example.apidealfinder.dto.ResumenGasto;
import com.example.apidealfinder.security.UsuarioAutenticado;
import com.example.apidealfinder.service.CompraService;
import com.example.apidealfinder.service.PresupuestoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/compras")
@RequiredArgsConstructor
public class CompraController {

	private final CompraService compras;

	/** Compras recientes (lista «Compras recientes» de la pantalla Presupuesto). */
	@GetMapping
	public List<CompraRespuesta> recientes(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@RequestParam(name = "limite", defaultValue = "10") int limite) {
		return compras.recientes(usuario.id(), limite);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CompraResultado registrar(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@Valid @RequestBody CompraRequest r) {
		return compras.registrar(usuario.id(), r);
	}

	/** Gasto mes a mes del año indicado (por defecto, el actual) para el gráfico. */
	@GetMapping("/resumen")
	public ResumenGasto resumen(@AuthenticationPrincipal UsuarioAutenticado usuario,
			@RequestParam(name = "anio", required = false) Integer anio) {
		int a = anio != null ? anio : LocalDate.now(PresupuestoService.ZONA).getYear();
		return compras.resumen(usuario.id(), a);
	}
}
