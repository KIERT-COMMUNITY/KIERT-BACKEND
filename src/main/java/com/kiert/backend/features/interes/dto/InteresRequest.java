package com.kiert.backend.features.interes.dto;

import java.util.List;

/**
 * DTO de entrada para reemplazar los intereses del usuario.
 * Ejemplo de body JSON:
 * <pre>
 *   { "intereses": ["app", "juego", "psicologia"] }
 * </pre>
 */
public record InteresRequest(List<String> intereses) {}