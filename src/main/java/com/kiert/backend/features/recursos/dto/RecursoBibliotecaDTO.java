package com.kiert.backend.features.recursos.dto;

import java.time.Instant;
import java.util.List;

public record RecursoBibliotecaDTO(
        Long id,
        String titulo,
        String descripcion,
        String url,
        String categoria,
        String subcategoria,
        String imagen,
        String autor,
        String plataforma,
        String duracion,
        String nivel,
        Boolean destacado,
        Boolean esUsuario,
        Long usuarioId,
        String usuarioNombre,
        Instant fechaAgregado,
        Instant fechaActualizacion,
        List<String> tags,

        // ===== NUEVOS CAMPOS REPOSITORIO =====
        Boolean esRepositorio,
        String repoOwner,
        String repoName,
        String repoLenguaje,
        Integer repoEstrellas,
        Integer repoForks,
        Instant repoActualizado
) {}