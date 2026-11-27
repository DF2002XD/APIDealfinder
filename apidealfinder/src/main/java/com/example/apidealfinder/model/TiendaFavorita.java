package com.example.apidealfinder.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Relación N:M entre usuarios y tiendas de CheapShark (clave compuesta usuario + tienda). */
@Entity
@Table(name = "tienda_favorita")
@Getter
@Setter
@NoArgsConstructor
public class TiendaFavorita {

	@EmbeddedId
	private TiendaFavoritaId id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@MapsId("usuarioId")
	@JoinColumn(name = "usuario_id")
	private Usuario usuario;

	public TiendaFavorita(Usuario usuario, String tiendaId) {
		this.usuario = usuario;
		this.id = new TiendaFavoritaId(usuario.getId(), tiendaId);
	}
}
