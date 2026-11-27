package com.example.apidealfinder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.apidealfinder.model.TiendaFavorita;
import com.example.apidealfinder.model.TiendaFavoritaId;

public interface TiendaFavoritaRepository extends JpaRepository<TiendaFavorita, TiendaFavoritaId> {

	List<TiendaFavorita> findByIdUsuarioId(Long usuarioId);

	void deleteByIdUsuarioId(Long usuarioId);
}
