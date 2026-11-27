package com.example.apidealfinder.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.apidealfinder.model.Compra;

public interface CompraRepository extends JpaRepository<Compra, Long> {

	List<Compra> findByUsuarioIdOrderByFechaDesc(Long usuarioId, Pageable pagina);

	List<Compra> findByUsuarioIdAndFechaGreaterThanEqualAndFechaLessThan(Long usuarioId, LocalDateTime desde,
			LocalDateTime hasta);

	void deleteByUsuarioId(Long usuarioId);
}
