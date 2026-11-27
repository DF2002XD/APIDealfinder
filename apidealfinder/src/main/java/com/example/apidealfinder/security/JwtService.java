package com.example.apidealfinder.security;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;
import org.springframework.stereotype.Service;
import com.example.apidealfinder.config.JwtProperties;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/** Crea y valida las fichas de acceso (JWT firmado con HS256). */
@Service
public class JwtService {

	private final JwtProperties propiedades;
	private final byte[] clave;

	public JwtService(JwtProperties propiedades) {
		this.propiedades = propiedades;
		byte[] bytes = propiedades.secreto().getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("app.jwt.secreto debe tener al menos 32 caracteres");
		}
		this.clave = bytes;
	}

	public String crearAccessToken(Long usuarioId, String correo) {
		Instant ahora = Instant.now();
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
			.subject(String.valueOf(usuarioId))
			.claim("correo", correo)
			.issueTime(Date.from(ahora))
			.expirationTime(Date.from(ahora.plus(propiedades.accessMinutos(), ChronoUnit.MINUTES)))
			.build();
		try {
			SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
			jwt.sign(new MACSigner(clave));
			return jwt.serialize();
		} catch (JOSEException e) {
			throw new IllegalStateException("No se pudo firmar la ficha de acceso", e);
		}
	}

	/** Devuelve la persona usuaria si la ficha es auténtica y no ha caducado; si no, vacío. */
	public Optional<UsuarioAutenticado> validar(String token) {
		try {
			SignedJWT jwt = SignedJWT.parse(token);
			if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm()) || !jwt.verify(new MACVerifier(clave))) {
				return Optional.empty();
			}
			JWTClaimsSet claims = jwt.getJWTClaimsSet();
			Date caducidad = claims.getExpirationTime();
			if (caducidad == null || caducidad.before(new Date())) {
				return Optional.empty();
			}
			return Optional.of(new UsuarioAutenticado(Long.valueOf(claims.getSubject()), claims.getStringClaim("correo")));
		} catch (ParseException | JOSEException | NumberFormatException e) {
			return Optional.empty();
		}
	}

	public long segundosAccessToken() {
		return propiedades.accessMinutos() * 60;
	}
}
