package com.example.apidealfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.apidealfinder.model.Deseo;

public interface DeseoRepository extends JpaRepository<Deseo, Long> {

	List<Deseo> findByUsuarioIdOrderByFechaAltaDesc(Long usuarioId);

	Optional<Deseo> findByIdAndUsuarioId(Long id, Long usuarioId);

	Optional<Deseo> findByUsuarioIdAndGameId(Long usuarioId, String gameId);

	boolean existsByUsuarioIdAndGameId(Long usuarioId, String gameId);

	void deleteByUsuarioId(Long usuarioId);
}
