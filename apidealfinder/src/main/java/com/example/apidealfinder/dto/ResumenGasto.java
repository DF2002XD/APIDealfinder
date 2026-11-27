package com.example.apidealfinder.dto;

import java.math.BigDecimal;
import java.util.List;

/** Gasto de un año, mes a mes (siempre 12 valores), para el gráfico de la pantalla Presupuesto. */
public record ResumenGasto(int anio, BigDecimal totalAnio, List<GastoMes> gastoPorMes) {
}
