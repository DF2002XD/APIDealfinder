package com.example.apidealfinder.dto;

import java.util.List;

import com.example.apidealfinder.model.Usuario;

public record UsuarioRespuesta(Long id, String nombreUsuario, String correo, String moneda, boolean avisosOfertas,
		List<String> tiendasPreferidas, PresupuestoRespuesta presupuesto) {

	public static UsuarioRespuesta de(Usuario u) {
		return de(u, List.of(), null);
	}

	public static UsuarioRespuesta de(Usuario u, List<String> tiendasPreferidas) {
		return de(u, tiendasPreferidas, null);
	}

	public static UsuarioRespuesta de(Usuario u, List<String> tiendasPreferidas, PresupuestoRespuesta presupuesto) {
		return new UsuarioRespuesta(u.getId(), u.getNombreUsuario(), u.getCorreo(), u.getMoneda(), u.isAvisosOfertas(),
			tiendasPreferidas, presupuesto);
	}
}
