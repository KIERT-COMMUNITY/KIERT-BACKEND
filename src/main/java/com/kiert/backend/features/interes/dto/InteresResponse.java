package com.kiert.backend.features.interes.dto;

/**
 * DTO de salida para un interés del usuario.
 *
 * @param categoriaSlug slug normalizado (ej: "app", "juego", "psicologia")
 * @param peso          1 = normal, 2 = interesa mucho, 3 = favorito
 */
public record InteresResponse(String categoriaSlug, Integer peso) {}