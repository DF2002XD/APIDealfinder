package com.example.apidealfinder.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "nombre_usuario", nullable = false, unique = true, length = 30)
	private String nombreUsuario;

	@Column(nullable = false, unique = true, length = 120)
	private String correo;

	@Column(name = "hash_contrasena", nullable = false, length = 100)
	private String hashContrasena;

	@Column(nullable = false, length = 3)
	private String moneda = "USD";

	@Column(name = "avisos_ofertas", nullable = false)
	private boolean avisosOfertas = true;

	@Column(name = "fecha_alta", nullable = false)
	private LocalDateTime fechaAlta = LocalDateTime.now();
}
