package com.example.apidealfinder.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.apidealfinder.model.Sesion;

public interface SesionRepository extends JpaRepository<Sesion, Long> {

	Optional<Sesion> findByHuellaToken(String huellaToken);

	@Modifying
	@Query("update Sesion s set s.revocado = true where s.usuario.id = :usuarioId and s.revocado = false")
	int revocarTodas(@Param("usuarioId") Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}
