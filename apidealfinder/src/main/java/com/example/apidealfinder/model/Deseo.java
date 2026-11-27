package com.example.apidealfinder.model;

import java.math.BigDecimal;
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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Juego de la lista de deseos. gameId es el identificador de CheapShark. */
@Entity
@Table(name = "deseo", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_id", "game_id" }))
@Getter
@Setter
@NoArgsConstructor
public class Deseo {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(name = "game_id", nullable = false, length = 20)
	private String gameId;

	@Column(nullable = false, length = 200)
	private String titulo;

	/** Carátula de CheapShark (campo thumb). La lista de deseos la muestra sin tener que pedirla otra vez. */
	@Column(name = "thumb_url", length = 500)
	private String thumbUrl;

	@Column(name = "precio_referencia", precision = 10, scale = 2)
	private BigDecimal precioReferencia;

	@Column(name = "fecha_alta", nullable = false)
	private LocalDateTime fechaAlta = LocalDateTime.now();
}
