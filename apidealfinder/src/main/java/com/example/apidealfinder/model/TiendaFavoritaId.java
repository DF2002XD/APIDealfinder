package com.example.apidealfinder.model;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class TiendaFavoritaId implements Serializable {

	@Column(name = "usuario_id")
	private Long usuarioId;

	@Column(name = "tienda_id", length = 10)
	private String tiendaId;
}
