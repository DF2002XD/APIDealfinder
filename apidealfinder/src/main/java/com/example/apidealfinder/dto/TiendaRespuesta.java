package com.example.apidealfinder.dto;

/** Tienda de CheapShark. Los ids son los mismos que se guardan como tiendas favoritas. Las imágenes son URLs absolutas. */
public record TiendaRespuesta(String id, String nombre, boolean activa, String logoUrl, String iconoUrl, String bannerUrl) {
}
