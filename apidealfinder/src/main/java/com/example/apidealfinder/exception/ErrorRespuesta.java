package com.example.apidealfinder.exception;

import java.util.Map;

public record ErrorRespuesta(String codigo, String mensaje, Map<String, String> detalles) {
}
