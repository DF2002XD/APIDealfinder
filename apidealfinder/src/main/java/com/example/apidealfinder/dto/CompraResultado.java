package com.example.apidealfinder.dto;

/** Resultado de marcar un juego como comprado: la compra y el presupuesto con el saldo ya actualizado. */
public record CompraResultado(CompraRespuesta compra, PresupuestoRespuesta presupuesto, boolean sinPresupuesto) {
}
