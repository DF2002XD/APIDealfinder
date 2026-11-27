package com.example.apidealfinder;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.apidealfinder.dto.DeseoRequest;
import com.example.apidealfinder.dto.DeseoToggleRespuesta;
import com.example.apidealfinder.model.Deseo;
import com.example.apidealfinder.model.Usuario;
import com.example.apidealfinder.repository.DeseoRepository;
import com.example.apidealfinder.repository.UsuarioRepository;
import com.example.apidealfinder.service.DeseoService;

class DeseoServiceTest {

	private final Set<String> juegosGuardados = new HashSet<>();
	private DeseoService servicio;
	private Deseo guardado;
	private Deseo existente;

	@BeforeEach
	void preparar() {
		DeseoRepository deseos = falso(DeseoRepository.class, (metodo, argumentos) -> switch (metodo) {
			case "existsByUsuarioIdAndGameId" -> juegosGuardados.contains((String) argumentos[1]);
			case "findByUsuarioIdAndGameId" -> juegosGuardados.contains((String) argumentos[1])
				? Optional.of(existente) : Optional.empty();
			case "delete" -> {
				Deseo d = (Deseo) argumentos[0];
				juegosGuardados.remove(d.getGameId());
				yield null;
			}
			case "flush" -> null;
			case "save" -> {
				guardado = (Deseo) argumentos[0];
				juegosGuardados.add(guardado.getGameId());
				yield guardado;
			}
			default -> throw new UnsupportedOperationException(metodo);
		});
		UsuarioRepository usuarios = falso(UsuarioRepository.class,
			(metodo, argumentos) -> metodo.equals("getReferenceById") ? new Usuario() : null);
		servicio = new DeseoService(deseos, usuarios);
	}

	@Test
	void toggleAnadeJuegoQueAunNoEstaGuardado() {
		DeseoToggleRespuesta respuesta = servicio.alternar(7L,
			new DeseoRequest("242112", "The Quarry", "https://ejemplo.com/the-quarry.jpg", new BigDecimal("0.00")));

		assertThat(respuesta).isEqualTo(new DeseoToggleRespuesta("242112", true));
		assertThat(guardado.getTitulo()).isEqualTo("The Quarry");
		assertThat(guardado.getThumbUrl()).isEqualTo("https://ejemplo.com/the-quarry.jpg");
		assertThat(juegosGuardados).contains("242112");
	}

	@Test
	void toggleQuitaJuegoQueYaEstaGuardado() {
		juegosGuardados.add("242112");
		existente = new Deseo();
		existente.setGameId("242112");

		DeseoToggleRespuesta respuesta = servicio.alternar(7L,
			new DeseoRequest("242112", "The Quarry", null, BigDecimal.ZERO));

		assertThat(respuesta).isEqualTo(new DeseoToggleRespuesta("242112", false));
		assertThat(juegosGuardados).doesNotContain("242112");
	}

	@FunctionalInterface
	private interface Respuesta {
		Object de(String metodo, Object[] argumentos);
	}

	@SuppressWarnings("unchecked")
	private static <T> T falso(Class<T> tipo, Respuesta respuesta) {
		return (T) Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[] { tipo }, (proxy, metodo, argumentos) -> {
			if (metodo.getDeclaringClass() == Object.class) {
				return switch (metodo.getName()) {
					case "toString" -> "falso " + tipo.getSimpleName();
					case "hashCode" -> System.identityHashCode(proxy);
					default -> proxy == argumentos[0];
				};
			}
			return respuesta.de(metodo.getName(), argumentos == null ? new Object[0] : argumentos);
		});
	}
}
