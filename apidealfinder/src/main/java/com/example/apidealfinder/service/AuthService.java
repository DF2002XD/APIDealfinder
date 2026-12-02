package com.example.apidealfinder.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.apidealfinder.config.JwtProperties;
import com.example.apidealfinder.config.RecuperacionProperties;
import com.example.apidealfinder.dto.AuthRespuesta;
import com.example.apidealfinder.dto.LoginRequest;
import com.example.apidealfinder.dto.RegistroRequest;
import com.example.apidealfinder.dto.UsuarioRespuesta;
import com.example.apidealfinder.exception.ApiException;
import com.example.apidealfinder.model.Sesion;
import com.example.apidealfinder.model.TokenRecuperacion;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.SesionRepository;
import com.example.apidealfinder.repository.TokenRecuperacionRepository;
import com.example.apidealfinder.repository.UsuarioRepository;
import com.example.apidealfinder.security.JwtService;
import com.example.apidealfinder.security.Tokens;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final int INTENTOS_MAXIMOS_CODIGO = 5;

	private final UsuarioRepository usuarios;
	private final SesionRepository sesiones;
	private final TokenRecuperacionRepository recuperaciones;
	private final PasswordEncoder codificador;
	private final JwtService jwt;
	private final JwtProperties jwtPropiedades;
	private final RecuperacionProperties recuperacionPropiedades;
	private final MailService correo;

	@Transactional
	public AuthRespuesta registrar(RegistroRequest r) {
		String email = normalizar(r.correo());
		if (usuarios.existsByCorreo(email)) {
			throw new ApiException(HttpStatus.CONFLICT, "CORREO_EN_USO", "Ya existe una cuenta con ese correo");
		}
		if (usuarios.existsByNombreUsuario(r.nombreUsuario())) {
			throw new ApiException(HttpStatus.CONFLICT, "USUARIO_EN_USO", "Ese nombre de usuario ya está cogido");
		}
		Usuario u = new Usuario();
		u.setNombreUsuario(r.nombreUsuario());
		u.setCorreo(email);
		u.setHashContrasena(codificador.encode(r.contrasena()));
		usuarios.save(u);
		return emitir(u, false);
	}

	@Transactional
	public AuthRespuesta login(LoginRequest r) {
		Usuario u = usuarios.findByCorreo(normalizar(r.correo()))
			.filter(x -> codificador.matches(r.contrasena(), x.getHashContrasena()))
			.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS",
				"Correo o contraseña incorrectos"));
		return emitir(u, r.mantenerSesion());
	}

	/** Rotación: cada ficha de renovación solo vale una vez y se cambia por otra nueva. */
	@Transactional
	public AuthRespuesta refrescar(String refreshToken) {
		Sesion s = sesiones.findByHuellaToken(Tokens.huella(refreshToken)).orElseThrow(AuthService::sesionNoValida);
		if (s.isRevocado() || !s.getCaducaEn().isAfter(LocalDateTime.now())) {
			throw sesionNoValida();
		}
		s.setRevocado(true);
		return emitir(s.getUsuario(), s.isLarga(), s.getFechaCreacion(), s.getCaducaEn());
	}

	@Transactional
	public void cerrarSesion(String refreshToken) {
		sesiones.findByHuellaToken(Tokens.huella(refreshToken)).ifPresent(s -> s.setRevocado(true));
	}

	/** Responde igual exista o no el correo, para no revelar qué cuentas hay. */
	@Transactional
	public void solicitarRecuperacion(String email) {
		usuarios.findByCorreo(normalizar(email)).ifPresent(u -> {
			String codigo = Tokens.codigoRecuperacion();
			recuperaciones.findActivasPorUsuarioId(u.getId()).forEach(t -> t.setUsado(true));
			TokenRecuperacion t = new TokenRecuperacion();
			t.setUsuario(u);
			t.setHashCodigo(codificador.encode(codigo));
			t.setCaducaEn(LocalDateTime.now().plusMinutes(recuperacionPropiedades.minutos()));
			recuperaciones.save(t);
			correo.enviarRecuperacion(u.getCorreo(), codigo);
		});
	}

	@Transactional(noRollbackFor = ApiException.class)
	public void restablecer(String email, String codigo, String nuevaContrasena) {
		Usuario u = usuarios.findByCorreo(normalizar(email)).orElseThrow(AuthService::codigoNoValido);
		List<TokenRecuperacion> activos = recuperaciones.findActivasPorUsuarioId(u.getId());
		if (activos.isEmpty()) {
			throw codigoNoValido();
		}
		TokenRecuperacion t = activos.get(0);
		if (!t.getCaducaEn().isAfter(LocalDateTime.now())) {
			t.setUsado(true);
			throw codigoNoValido();
		}
		if (!codificador.matches(codigo, t.getHashCodigo())) {
			t.setIntentosFallidos(t.getIntentosFallidos() + 1);
			if (t.getIntentosFallidos() >= INTENTOS_MAXIMOS_CODIGO) {
				t.setUsado(true);
			}
			throw codigoNoValido();
		}
		u.setHashContrasena(codificador.encode(nuevaContrasena));
		t.setUsado(true);
		sesiones.revocarTodas(u.getId());
	}

	private AuthRespuesta emitir(Usuario u, boolean larga) {
		LocalDateTime ahora = LocalDateTime.now();
		long dias = larga ? jwtPropiedades.refreshDiasLarga() : jwtPropiedades.refreshDiasCorta();
		LocalDateTime caducaEn = ahora.plusDays(dias);
		return emitir(u, larga, ahora, caducaEn);
	}

	private AuthRespuesta emitir(Usuario u, boolean larga, LocalDateTime fechaCreacion, LocalDateTime caducaEn) {
		String refresco = Tokens.aleatorio();
		Sesion s = new Sesion();
		s.setUsuario(u);
		s.setHuellaToken(Tokens.huella(refresco));
		s.setLarga(larga);
		s.setFechaCreacion(fechaCreacion);
		s.setCaducaEn(caducaEn);
		sesiones.save(s);
		return new AuthRespuesta(jwt.crearAccessToken(u.getId(), u.getCorreo()), refresco, jwt.segundosAccessToken(),
			UsuarioRespuesta.de(u));
	}

	private static String normalizar(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static ApiException sesionNoValida() {
		return new ApiException(HttpStatus.UNAUTHORIZED, "SESION_NO_VALIDA", "La sesión ha caducado; hay que iniciarla de nuevo");
	}

	private static ApiException codigoNoValido() {
		return new ApiException(HttpStatus.BAD_REQUEST, "CODIGO_NO_VALIDO",
			"El código no es válido, ha caducado o se han agotado los intentos");
	}
}
