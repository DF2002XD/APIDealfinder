package com.example.apidealfinder.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Código de recuperación de un solo uso; nunca se almacena el código en claro. */
@Entity
@Table(name = "token_recuperacion")
@Getter
@Setter
@NoArgsConstructor
public class TokenRecuperacion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(name = "huella_token", nullable = false, unique = true, length = 64)
	private String hashCodigo;

	@Column(name = "caduca_en", nullable = false)
	private LocalDateTime caducaEn;

	@Column(nullable = false)
	private boolean usado;

	@Column(name = "intentos_fallidos", nullable = false, columnDefinition = "integer not null default 0")
	private int intentosFallidos;
}
