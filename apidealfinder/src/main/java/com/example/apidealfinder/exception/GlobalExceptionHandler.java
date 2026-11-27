package com.example.apidealfinder.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ErrorRespuesta> negocio(ApiException e) {
		return ResponseEntity.status(e.getEstado()).body(new ErrorRespuesta(e.getCodigo(), e.getMessage(), null));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorRespuesta> validacion(MethodArgumentNotValidException e) {
		Map<String, String> detalles = new LinkedHashMap<>();
		e.getBindingResult().getFieldErrors().forEach(f -> detalles.putIfAbsent(f.getField(), f.getDefaultMessage()));
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
			.body(new ErrorRespuesta("VALIDACION", "Hay datos que no son válidos", detalles));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErrorRespuesta> jsonInvalido(HttpMessageNotReadableException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
			.body(new ErrorRespuesta("JSON_INVALIDO", "El cuerpo de la petición no es un JSON válido", null));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErrorRespuesta> integridad(DataIntegrityViolationException e) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(new ErrorRespuesta("CONFLICTO", "La operación choca con datos ya existentes", null));
	}
}
