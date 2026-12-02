package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.example.apidealfinder.config.JwtProperties;
import com.example.apidealfinder.config.RecuperacionProperties;
import com.example.apidealfinder.dto.LoginRequest;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Sesion;
import com.example.apidealfinder.model.TokenRecuperacion;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.SesionRepository;
import com.example.apidealfinder.repository.TokenRecuperacionRepository;
import com.example.apidealfinder.repository.UsuarioRepository;
import com.example.apidealfinder.security.JwtService;
import com.example.apidealfinder.security.Tokens;
import com.example.apidealfinder.service.AuthService;
import com.example.apidealfinder.service.MailService;

class AuthServiceRecoveryTest {

	private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
	private final SesionRepository sesiones = mock(SesionRepository.class);
	private final TokenRecuperacionRepository recuperaciones = mock(TokenRecuperacionRepository.class);
	private final PasswordEncoder codificador = new BCryptPasswordEncoder(4);
	private final JwtService jwt = mock(JwtService.class);
	private final MailService correo = mock(MailService.class);
	private final AuthService servicio = new AuthService(usuarios, sesiones, recuperaciones, codificador, jwt,
		new JwtProperties("0123456789abcdef0123456789abcdef", 15, 1, 30),
		new RecuperacionProperties(10, false), correo);

	@Test
	void enviaCodigoNumericoYGuardaSoloSuHash() {
		Usuario usuario = usuario();
		TokenRecuperacion codigoAnterior = recuperacion(usuario, "654321");
		when(usuarios.findByCorreo("jugador@correo.com")).thenReturn(Optional.of(usuario));
		when(recuperaciones.findActivasPorUsuarioId(usuario.getId())).thenReturn(List.of(codigoAnterior));

		servicio.solicitarRecuperacion(" JUGADOR@CORREO.COM ");

		var token = org.mockito.ArgumentCaptor.forClass(TokenRecuperacion.class);
		verify(recuperaciones).save(token.capture());
		var codigo = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(correo).enviarRecuperacion(eq(usuario.getCorreo()), codigo.capture());
		assertThat(codigo.getValue()).matches("[0-9]{6}");
		assertThat(token.getValue().getHashCodigo()).isNotEqualTo(codigo.getValue());
		assertThat(codificador.matches(codigo.getValue(), token.getValue().getHashCodigo())).isTrue();
		assertThat(token.getValue().getCaducaEn()).isAfter(LocalDateTime.now());
		assertThat(codigoAnterior.isUsado()).isTrue();
	}

	@Test
	void correoDesconocidoNoGeneraCodigoNiEnviaMensaje() {
		when(usuarios.findByCorreo("desconocido@correo.com")).thenReturn(Optional.empty());

		servicio.solicitarRecuperacion("desconocido@correo.com");

		verifyNoInteractions(correo);
	}

	@Test
	void codigoValidoCambiaContrasenaYRevocaSesiones() {
		Usuario usuario = usuario();
		TokenRecuperacion recuperacion = recuperacion(usuario, "123456");
		when(usuarios.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
		when(recuperaciones.findActivasPorUsuarioId(usuario.getId())).thenReturn(List.of(recuperacion));

		servicio.restablecer(usuario.getCorreo(), "123456", "NuevaContrasena789");

		assertThat(codificador.matches("NuevaContrasena789", usuario.getHashContrasena())).isTrue();
		assertThat(recuperacion.isUsado()).isTrue();
		verify(sesiones).revocarTodas(usuario.getId());
	}

	@Test
	void cincoCodigosIncorrectosBloqueanLaRecuperacion() {
		Usuario usuario = usuario();
		TokenRecuperacion recuperacion = recuperacion(usuario, "123456");
		when(usuarios.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
		when(recuperaciones.findActivasPorUsuarioId(usuario.getId()))
			.thenAnswer(invocation -> recuperacion.isUsado() ? List.of() : List.of(recuperacion));

		for (int intento = 0; intento < 5; intento++) {
			assertThatThrownBy(() -> servicio.restablecer(usuario.getCorreo(), "000000", "NuevaContrasena789"))
				.isInstanceOf(ApiException.class);
		}

		assertThat(recuperacion.getIntentosFallidos()).isEqualTo(5);
		assertThat(recuperacion.isUsado()).isTrue();
		assertThatThrownBy(() -> servicio.restablecer(usuario.getCorreo(), "123456", "NuevaContrasena789"))
			.isInstanceOf(ApiException.class);
	}

	@Test
	void codigoCaducadoNoPermiteRestablecer() {
		Usuario usuario = usuario();
		TokenRecuperacion recuperacion = recuperacion(usuario, "123456");
		recuperacion.setCaducaEn(LocalDateTime.now().minusSeconds(1));
		when(usuarios.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
		when(recuperaciones.findActivasPorUsuarioId(usuario.getId())).thenReturn(List.of(recuperacion));

		assertThatThrownBy(() -> servicio.restablecer(usuario.getCorreo(), "123456", "NuevaContrasena789"))
			.isInstanceOf(ApiException.class);

		assertThat(recuperacion.isUsado()).isTrue();
		verify(sesiones, org.mockito.Mockito.never()).revocarTodas(usuario.getId());
	}

	@Test
	void mantenerSesionDuraTreintaDiasDesdeElLoginAunqueSeRenueve() {
		Usuario usuario = usuario();
		when(usuarios.findByCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));

		var login = servicio.login(new LoginRequest(usuario.getCorreo(), "ContrasenaAnterior123", true));

		var captorInicial = org.mockito.ArgumentCaptor.forClass(Sesion.class);
		verify(sesiones).save(captorInicial.capture());
		Sesion sesionInicial = captorInicial.getValue();
		LocalDateTime fechaInicio = sesionInicial.getFechaCreacion();
		LocalDateTime caducaEn = sesionInicial.getCaducaEn();
		assertThat(Duration.between(fechaInicio, caducaEn)).isEqualTo(Duration.ofDays(30));

		when(sesiones.findByHuellaToken(Tokens.huella(login.refreshToken()))).thenReturn(Optional.of(sesionInicial));
		servicio.refrescar(login.refreshToken());

		var captorRenovada = org.mockito.ArgumentCaptor.forClass(Sesion.class);
		verify(sesiones, times(2)).save(captorRenovada.capture());
		Sesion sesionRenovada = captorRenovada.getAllValues().get(1);
		assertThat(sesionRenovada.getFechaCreacion()).isEqualTo(fechaInicio);
		assertThat(sesionRenovada.getCaducaEn()).isEqualTo(caducaEn);
		assertThat(sesionInicial.isRevocado()).isTrue();
	}

	private Usuario usuario() {
		Usuario usuario = new Usuario();
		usuario.setId(7L);
		usuario.setCorreo("jugador@correo.com");
		usuario.setHashContrasena(codificador.encode("ContrasenaAnterior123"));
		return usuario;
	}

	private TokenRecuperacion recuperacion(Usuario usuario, String codigo) {
		TokenRecuperacion recuperacion = new TokenRecuperacion();
		recuperacion.setUsuario(usuario);
		recuperacion.setHashCodigo(codificador.encode(codigo));
		recuperacion.setCaducaEn(LocalDateTime.now().plusMinutes(10));
		return recuperacion;
	}
}
