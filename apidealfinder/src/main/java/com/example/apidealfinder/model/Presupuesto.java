package com.example.apidealfinder.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** Presupuesto mensual (mes 1-12) o anual (mes 0). Un solo presupuesto por usuario, periodo, año y mes. */
@Entity
@Table(name = "presupuesto", uniqueConstraints = @UniqueConstraint(columnNames = { "usuario_id", "periodo", "anio", "mes" }))
@Getter
@Setter
@NoArgsConstructor
public class Presupuesto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Periodo periodo;

	@Column(nullable = false)
	private int anio;

	@Column(nullable = false)
	private int mes;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal importe;

	@Column(nullable = false)
	private boolean repetir;
}
