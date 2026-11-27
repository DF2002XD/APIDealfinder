package com.example.apidealfinder.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.apidealfinder.dto.AuthRespuesta;
import com.example.apidealfinder.dto.LoginRequest;
import com.example.apidealfinder.dto.RecuperarRequest;
import com.example.apidealfinder.dto.RegistroRequest;
import com.example.apidealfinder.dto.RestablecerRequest;
import com.example.apidealfinder.dto.TokenRequest;
import com.example.apidealfinder.service.AuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping({"/auth", "/api/auth"})
@RequiredArgsConstructor
public class AuthController {

	private final AuthService auth;

	@PostMapping({"/registro", "/register"})
	@ResponseStatus(HttpStatus.CREATED)
	public AuthRespuesta registro(@Valid @RequestBody RegistroRequest r) {
		return auth.registrar(r);
	}

	@PostMapping("/login")
	public AuthRespuesta login(@Valid @RequestBody LoginRequest r) {
		return auth.login(r);
	}

	@PostMapping("/refrescar")
	public AuthRespuesta refrescar(@Valid @RequestBody TokenRequest r) {
		return auth.refrescar(r.refreshToken());
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@Valid @RequestBody TokenRequest r) {
		auth.cerrarSesion(r.refreshToken());
	}

	@PostMapping({"/recuperar", "/recover"})
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void recuperar(@Valid @RequestBody RecuperarRequest r) {
		auth.solicitarRecuperacion(r.correo());
	}

	@PostMapping({"/restablecer", "/reset"})
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void restablecer(@Valid @RequestBody RestablecerRequest r) {
		auth.restablecer(r.correo(), r.codigo(), r.nuevaContrasena());
	}
}
