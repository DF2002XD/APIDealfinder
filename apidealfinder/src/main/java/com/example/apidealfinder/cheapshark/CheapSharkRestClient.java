package com.example.apidealfinder.cheapshark;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

import com.example.apidealfinder.exception.ApiException;

/** Cliente HTTP real de CheapShark. La lógica de negocio vive en OfertaService; aquí solo hay red. */
@Component
public class CheapSharkRestClient implements CheapSharkClient {

	private static final ParameterizedTypeReference<List<Map<String, Object>>> LISTA =
		new ParameterizedTypeReference<List<Map<String, Object>>>() {
		};

	private final RestClient http;

	public CheapSharkRestClient(
			@Value("${cheapshark.base-url:https://www.cheapshark.com}") String baseUrl,
			@Value("${cheapshark.user-agent:DealFinderApi/1.0}") String userAgent,
			@Value("${cheapshark.timeout-segundos:10}") long timeoutSegundos) {
		HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeoutSegundos)).build();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
		fabrica.setReadTimeout(Duration.ofSeconds(timeoutSegundos));
		this.http = RestClient.builder()
			.baseUrl(baseUrl)
			.requestFactory(fabrica)
			.defaultHeader(HttpHeaders.USER_AGENT, userAgent)
			.defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
			.build();
	}

	@Override
	public PaginaCruda ofertas(Map<String, String> parametros) {
		ResponseEntity<List<Map<String, Object>>> respuesta = pedir(() -> http.get()
			.uri(u -> construir(u, "/api/1.0/deals", parametros))
			.retrieve()
			.toEntity(LISTA));
		List<Map<String, Object>> cuerpo = respuesta.getBody() == null ? List.of() : respuesta.getBody();
		return new PaginaCruda(cuerpo, entero(respuesta.getHeaders().getFirst("X-Total-Page-Count")));
	}

	/** CheapShark responde con un objeto si conoce el juego y con una lista vacía si no. */
	@Override
	@SuppressWarnings("unchecked")
	public Map<String, Object> juego(String gameId) {
		Object cuerpo = pedir(() -> http.get()
			.uri(u -> construir(u, "/api/1.0/games", Map.of("id", gameId)))
			.retrieve()
			.body(Object.class));
		if (cuerpo instanceof Map<?, ?> mapa && mapa.get("info") != null) {
			return (Map<String, Object>) mapa;
		}
		return null;
	}

	@Override
	public List<Map<String, Object>> tiendas() {
		List<Map<String, Object>> cuerpo = pedir(() -> http.get().uri("/api/1.0/stores").retrieve().body(LISTA));
		return cuerpo == null ? List.of() : cuerpo;
	}

	/**
	 * Los valores van como variables de la URI para que se codifiquen del todo: un título con "&" o "+" no puede
	 * colarse como un parámetro más.
	 */
	private static URI construir(UriBuilder u, String ruta, Map<String, String> parametros) {
		u.path(ruta);
		parametros.keySet().forEach(k -> u.queryParam(k, "{" + k + "}"));
		return u.build(parametros);
	}

	private <T> T pedir(Supplier<T> llamada) {
		try {
			return llamada.get();
		} catch (RestClientResponseException e) {
			if (e.getStatusCode().value() == 429) {
				String espera = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
				throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PROVEEDOR_LIMITADO",
					"CheapShark limita las peticiones. Reintentar " + (espera == null ? "en unos minutos" : "en " + espera + " s"));
			}
			throw new ApiException(HttpStatus.BAD_GATEWAY, "PROVEEDOR_NO_DISPONIBLE",
				"CheapShark respondió con el error " + e.getStatusCode().value());
		} catch (RestClientException e) {
			throw new ApiException(HttpStatus.BAD_GATEWAY, "PROVEEDOR_NO_DISPONIBLE", "No se pudo contactar con CheapShark");
		}
	}

	private static int entero(String texto) {
		try {
			return texto == null ? 0 : Integer.parseInt(texto.trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
