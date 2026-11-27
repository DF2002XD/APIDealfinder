package com.example.apidealfinder.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.apidealfinder.model.Periodo;
import com.example.apidealfinder.model.Presupuesto;

public interface PresupuestoRepository extends JpaRepository<Presupuesto, Long> {

	List<Presupuesto> findByUsuarioIdOrderByAnioDescMesDesc(Long usuarioId);

	Optional<Presupuesto> findByIdAndUsuarioId(Long id, Long usuarioId);

	Optional<Presupuesto> findByUsuarioIdAndPeriodoAndAnioAndMes(Long usuarioId, Periodo periodo, int anio, int mes);

	List<Presupuesto> findByUsuarioIdAndPeriodoAndRepetirTrue(Long usuarioId, Periodo periodo);

	void deleteByUsuarioId(Long usuarioId);
}
