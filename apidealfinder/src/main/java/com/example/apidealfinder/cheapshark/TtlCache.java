package com.example.apidealfinder.cheapshark;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Caché en memoria con caducidad. CheapShark limita las peticiones y todas las que hace la aplicación salen de la
 * misma dirección, así que las respuestas repetidas se sirven de aquí durante unos minutos.
 */
public final class TtlCache<V> {

	private record Entrada<V>(V valor, long caducaEn) {
	}

	private final long ttlMs;
	private final int maxEntradas;
	private final LongSupplier reloj;
	private final Map<String, Entrada<V>> entradas = new ConcurrentHashMap<>();

	public TtlCache(Duration ttl, int maxEntradas) {
		this(ttl, maxEntradas, System::currentTimeMillis);
	}

	public TtlCache(Duration ttl, int maxEntradas, LongSupplier relojMs) {
		this.ttlMs = ttl.toMillis();
		this.maxEntradas = maxEntradas;
		this.reloj = relojMs;
	}

	public Optional<V> obtener(String clave) {
		Entrada<V> e = entradas.get(clave);
		if (e == null) {
			return Optional.empty();
		}
		if (e.caducaEn() <= reloj.getAsLong()) {
			entradas.remove(clave, e);
			return Optional.empty();
		}
		return Optional.of(e.valor());
	}

	public void guardar(String clave, V valor) {
		if (entradas.size() >= maxEntradas) {
			long ahora = reloj.getAsLong();
			entradas.entrySet().removeIf(e -> e.getValue().caducaEn() <= ahora);
			if (entradas.size() >= maxEntradas) {
				entradas.clear();
			}
		}
		entradas.put(clave, new Entrada<>(valor, reloj.getAsLong() + ttlMs));
	}
}
