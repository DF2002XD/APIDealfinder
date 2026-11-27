package com.example.apidealfinder.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Identificadores de tienda de CheapShark (storeID). */
public record TiendasRequest(@NotNull List<@NotBlank @Size(max = 10) String> tiendaIds) {
}
