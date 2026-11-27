package com.example.apidealfinder.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.apidealfinder.model.TokenRecuperacion;

public interface TokenRecuperacionRepository extends JpaRepository<TokenRecuperacion, Long> {

	@Query(value = "select * from token_recuperacion where usuario_id = :usuarioId and usado = false "
		+ "order by id desc for update", nativeQuery = true)
	List<TokenRecuperacion> findActivasPorUsuarioId(@Param("usuarioId") Long usuarioId);

	void deleteByUsuarioId(Long usuarioId);
}
