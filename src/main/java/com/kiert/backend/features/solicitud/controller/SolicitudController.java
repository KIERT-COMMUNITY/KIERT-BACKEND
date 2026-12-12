// src/main/java/com/kiert/backend/features/solicitud/controller/SolicitudController.java
package com.kiert.backend.features.solicitud.controller;

import com.kiert.backend.features.solicitud.dto.EnviarSolicitudDTO;
import com.kiert.backend.features.solicitud.service.SolicitudContactoService;
import com.kiert.backend.features.notificaciones.service.NotificacionService;
import com.kiert.backend.security.UsuarioActual;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/solicitudes")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class SolicitudController {

    private final SolicitudContactoService solicitudService;
    private final NotificacionService notificacionService;
    private final UsuarioActual usuarioActual;

    // ============================================================
    // SOLICITUDES — LISTAR
    // ============================================================

    @GetMapping("/pendientes")
    public ResponseEntity<?> listarPendientesRecibidas() {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();
        return ResponseEntity.ok(solicitudService.listarPendientesRecibidas(usuarioId));
    }

    @GetMapping("/enviadas")
    public ResponseEntity<?> listarPendientesEnviadas() {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();
        return ResponseEntity.ok(solicitudService.listarPendientesEnviadas(usuarioId));
    }

    @GetMapping("/pendientes/count")
    public ResponseEntity<?> contarPendientes() {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();
        long total = solicitudService.contarPendientesRecibidas(usuarioId);
        return ResponseEntity.ok(Map.of("total", total));
    }

    // ============================================================
    // SOLICITUDES — CREAR
    // ============================================================

    @PostMapping
    public ResponseEntity<?> enviarSolicitud(@Valid @RequestBody EnviarSolicitudDTO request) {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();

        try {
            var solicitud = solicitudService.enviarSolicitud(usuarioId, request.usuarioId());

            try {
                notificacionService.crearNotificacionSolicitud(usuarioId, request.usuarioId());
            } catch (Exception e) {
                log.error("Error creando notificación de solicitud: {}", e.getMessage());
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(solicitud);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ============================================================
    // SOLICITUDES — ACCIONES
    // ============================================================

    @PostMapping("/{id}/aceptar")
    public ResponseEntity<?> aceptar(@PathVariable Long id) {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();

        try {
            solicitudService.aceptarSolicitud(id, usuarioId);
            return ResponseEntity.ok(Map.of("mensaje", "Solicitud aceptada"));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/rechazar")
    public ResponseEntity<?> rechazar(@PathVariable Long id) {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();

        try {
            solicitudService.rechazarSolicitud(id, usuarioId);
            return ResponseEntity.ok(Map.of("mensaje", "Solicitud rechazada"));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<?> cancelar(@PathVariable Long id) {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();

        try {
            solicitudService.cancelarSolicitud(id, usuarioId);
            return ResponseEntity.ok(Map.of("mensaje", "Solicitud cancelada"));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ============================================================
    // CONTACTOS (amigos) — ✅ NUEVO
    // ============================================================

    @GetMapping("/contactos")
    public ResponseEntity<?> listarContactos() {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();
        return ResponseEntity.ok(solicitudService.listarContactos(usuarioId));
    }

    @GetMapping("/contactos/count")
    public ResponseEntity<?> contarContactos() {
        Long usuarioId = usuarioActual.id();
        if (usuarioId == null) return noAuth();
        long total = solicitudService.contarContactos(usuarioId);
        return ResponseEntity.ok(Map.of("total", total));
    }

    @DeleteMapping("/contactos/{usuarioId}")
    public ResponseEntity<?> eliminarContacto(@PathVariable Long usuarioId) {
        Long actual = usuarioActual.id();
        if (actual == null) return noAuth();

        try {
            solicitudService.eliminarContacto(actual, usuarioId);
            return ResponseEntity.ok(Map.of("mensaje", "Contacto eliminado"));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ============================================================
    // HELPER
    // ============================================================

    private ResponseEntity<?> noAuth() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Usuario no autenticado"));
    }
}