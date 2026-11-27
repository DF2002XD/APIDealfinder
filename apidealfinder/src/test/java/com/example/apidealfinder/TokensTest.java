package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.example.apidealfinder.security.Tokens;

class TokensTest {

	@Test
	void lasFichasAleatoriasNoSeRepiten() {
		assertThat(Tokens.aleatorio()).isNotEqualTo(Tokens.aleatorio());
	}

	@Test
	void codigoRecuperacionTieneSeisCifras() {
		assertThat(Tokens.codigoRecuperacion()).matches("[0-9]{6}");
	}

	@Test
	void laHuellaEsDeterministaYDeSesentaYCuatroCaracteres() {
		String huella = Tokens.huella("abc");

		assertThat(huella).hasSize(64).isEqualTo(Tokens.huella("abc"));
		assertThat(huella).isNotEqualTo(Tokens.huella("abd"));
	}
}
