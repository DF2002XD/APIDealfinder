package com.example.apidealfinder.dto;

import java.math.BigDecimal;

import com.example.apidealfinder.model.Periodo;

/** heredado = true cuando el presupuesto del mes se toma de uno anterior marcado como «repetir». */
public record PresupuestoRespuesta(Long id, Periodo periodo, int anio, int mes, BigDecimal importe,
		BigDecimal gastado, BigDecimal saldo, boolean repetir, boolean heredado) {
}
