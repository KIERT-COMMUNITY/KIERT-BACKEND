package com.kiert.backend.features.solicitud.dto;

// src/main/java/com/kiert/backend/features/solicitud/dto/ContactoDTO.java
public record ContactoDTO(
        Long id,
        String nombreUsuario,
        String fotoPerfilUrl,
        String bio,
        Boolean enLinea,
        java.time.Instant fechaContacto
) {}