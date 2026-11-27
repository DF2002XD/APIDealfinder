package com.example.apidealfinder.dto;

public record AuthRespuesta(String accessToken, String refreshToken, long expiraEnSegundos, UsuarioRespuesta usuario) {
}
