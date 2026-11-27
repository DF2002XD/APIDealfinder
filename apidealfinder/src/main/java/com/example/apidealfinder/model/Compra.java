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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Compra registrada: conserva el título y el precio pagado aunque después cambien en la tienda. */
@Entity
@Table(name = "compra")
@Getter
@Setter
@NoArgsConstructor
public class Compra {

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

	@Column(name = "tienda_id", nullable = false, length = 10)
	private String tiendaId;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal precio;

	@Column(nullable = false, length = 3)
	private String moneda;

	@Column(nullable = false)
	private LocalDateTime fecha;
}
