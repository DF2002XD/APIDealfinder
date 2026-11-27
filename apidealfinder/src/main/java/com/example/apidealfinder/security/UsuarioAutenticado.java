package com.example.apidealfinder.security;

/** Persona usuaria que ha presentado una ficha de acceso válida. */
public record UsuarioAutenticado(Long id, String correo) {
}
