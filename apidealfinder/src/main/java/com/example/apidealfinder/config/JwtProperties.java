package com.example.apidealfinder.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Ajustes de las fichas de acceso (JWT) y de renovación. Prefijo: app.jwt */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secreto, long accessMinutos, long refreshDiasCorta, long refreshDiasLarga) {
}
