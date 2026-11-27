package com.example.apidealfinder.dto;

import java.util.List;

/** totalPaginas es el que informa CheapShark; hayMas indica si merece la pena pedir la página siguiente. */
public record PaginaOfertasRespuesta(List<OfertaRespuesta> ofertas, int pagina, int tamanio, int totalPaginas,
		boolean hayMas, String moneda) {
}
