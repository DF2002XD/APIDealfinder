package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.example.apidealfinder.config.JwtProperties;
import com.example.apidealfinder.security.JwtService;
import com.example.apidealfinder.security.UsuarioAutenticado;

class JwtServiceTest {

	private static final String SECRETO = "0123456789abcdef0123456789abcdef";

	private JwtService servicio(String secreto, long minutos) {
		return new JwtService(new JwtProperties(secreto, minutos, 1, 30));
	}

	@Test
	void unaFichaValidaIdentificaALaPersonaUsuaria() {
		JwtService jwt = servicio(SECRETO, 15);
		String ficha = jwt.crearAccessToken(7L, "jugador@correo.com");

		assertThat(jwt.validar(ficha)).contains(new UsuarioAutenticado(7L, "jugador@correo.com"));
	}

	@Test
	void unaFichaFirmadaConOtroSecretoSeRechaza() {
		String ficha = servicio("fedcba9876543210fedcba9876543210", 15).crearAccessToken(7L, "a@b.es");

		assertThat(servicio(SECRETO, 15).validar(ficha)).isEmpty();
	}

	@Test
	void unaFichaCaducadaSeRechaza() {
		JwtService jwt = servicio(SECRETO, -1);

		assertThat(jwt.validar(jwt.crearAccessToken(7L, "a@b.es"))).isEmpty();
	}

	@Test
	void textoQueNoEsUnaFichaSeRechaza() {
		assertThat(servicio(SECRETO, 15).validar("esto-no-es-un-jwt")).isEmpty();
	}

	@Test
	void unSecretoCortoImpideArrancar() {
		assertThatThrownBy(() -> servicio("corto", 15)).isInstanceOf(IllegalStateException.class);
	}
}
