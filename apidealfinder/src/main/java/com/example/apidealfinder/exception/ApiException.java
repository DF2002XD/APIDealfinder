package com.example.apidealfinder.exception;

import org.springframework.http.HttpStatus;

/** Error de negocio con estado HTTP y un código estable que la aplicación Android puede interpretar. */
public class ApiException extends RuntimeException {

	private final HttpStatus estado;
	private final String codigo;

	public ApiException(HttpStatus estado, String codigo, String mensaje) {
		super(mensaje);
		this.estado = estado;
		this.codigo = codigo;
	}

	public HttpStatus getEstado() {
		return estado;
	}

	public String getCodigo() {
		return codigo;
	}
}
