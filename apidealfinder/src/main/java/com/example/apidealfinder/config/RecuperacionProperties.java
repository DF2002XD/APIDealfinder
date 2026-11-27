package com.example.apidealfinder.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Ajustes de la recuperación de contraseña. Prefijo: app.recuperacion */
@ConfigurationProperties(prefix = "app.recuperacion")
public record RecuperacionProperties(long minutos, boolean registrarCodigoEnLog) {
}
