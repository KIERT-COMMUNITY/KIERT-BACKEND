// src/main/java/com/kiert/backend/features/solicitud/service/impl/SolicitudContactoServiceImpl.java
package com.kiert.backend.features.solicitud.service.impl;

import com.kiert.backend.entity.SolicitudContacto;
import com.kiert.backend.entity.SolicitudContacto.EstadoSolicitud;
import com.kiert.backend.entity.Usuario;
import com.kiert.backend.features.solicitud.dto.SolicitudContactoDTO;
import com.kiert.backend.features.solicitud.repository.SolicitudContactoRepository;
import com.kiert.backend.features.solicitud.service.SolicitudContactoService;
import com.kiert.backend.features.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SolicitudContactoServiceImpl implements SolicitudContactoService {

    private final SolicitudContactoRepository repo;
    private final UsuarioRepository usuarioRepo;

    // ============================================================
    // LISTAR
    // ============================================================

    @Override
    public List<SolicitudContactoDTO> listarPendientesRecibidas(Long usuarioId) {
        return repo.findByReceptorIdAndEstado(usuarioId, EstadoSolicitud.PENDIENTE)
                .stream()
                .map(s -> toDTO(s, false))  // mostrar al EMISOR
                .toList();
    }

    @Override
    public List<SolicitudContactoDTO> listarPendientesEnviadas(Long usuarioId) {
        return repo.findByEmisorIdAndEstado(usuarioId, EstadoSolicitud.PENDIENTE)
                .stream()
                .map(s -> toDTO(s, true))   // mostrar al RECEPTOR
                .toList();
    }

    @Override
    public long contarPendientesRecibidas(Long usuarioId) {
        return repo.contarRecibidasPendientes(usuarioId);
    }

    // ============================================================
    // CREAR
    // ============================================================

    @Override
    @Transactional
    public SolicitudContactoDTO enviarSolicitud(Long emisorId, Long receptorId) {
        if (emisorId.equals(receptorId)) {
            throw new IllegalStateException("No puedes enviarte una solicitud a ti mismo");
        }

        if (repo.sonContactos(emisorId, receptorId)) {
            throw new IllegalStateException("Ya son contactos");
        }

        // Verificar solicitud existente en cualquier dirección
        var existente = repo.findByUsuariosYEstado(emisorId, receptorId, EstadoSolicitud.PENDIENTE);
        if (existente.isPresent()) {
            throw new IllegalStateException("Ya existe una solicitud pendiente entre ustedes");
        }

        Usuario emisor = usuarioRepo.findById(emisorId)
                .orElseThrow(() -> new IllegalStateException("Emisor no encontrado"));
        Usuario receptor = usuarioRepo.findById(receptorId)
                .orElseThrow(() -> new IllegalStateException("Receptor no encontrado"));

        SolicitudContacto s = new SolicitudContacto();
        s.setEmisor(emisor);
        s.setReceptor(receptor);
        s.setEstado(EstadoSolicitud.PENDIENTE);
        s.setFechaSolicitud(Instant.now());

        return toDTO(repo.save(s), true);  // al emisor le mostramos el receptor
    }

    // ============================================================
    // ACCIONES
    // ============================================================

    @Override
    @Transactional
    public void aceptarSolicitud(Long solicitudId, Long receptorId) {
        if (!repo.esReceptorDeSolicitud(solicitudId, receptorId)) {
            throw new SecurityException("No puedes aceptar esta solicitud");
        }
        int actualizadas = repo.aceptarEnLote(List.of(solicitudId), receptorId, Instant.now());
        if (actualizadas == 0) {
            throw new IllegalStateException("La solicitud ya no está pendiente");
        }
    }

    @Override
    @Transactional
    public void rechazarSolicitud(Long solicitudId, Long receptorId) {
        if (!repo.esReceptorDeSolicitud(solicitudId, receptorId)) {
            throw new SecurityException("No puedes rechazar esta solicitud");
        }
        int actualizadas = repo.rechazarEnLote(List.of(solicitudId), receptorId, Instant.now());
        if (actualizadas == 0) {
            throw new IllegalStateException("La solicitud ya no está pendiente");
        }
    }

    @Override
    @Transactional
    public void cancelarSolicitud(Long solicitudId, Long emisorId) {
        if (!repo.esEmisorDeSolicitud(solicitudId, emisorId)) {
            throw new SecurityException("No puedes cancelar esta solicitud");
        }
        int actualizadas = repo.cancelarEnLote(List.of(solicitudId), emisorId, Instant.now());
        if (actualizadas == 0) {
            throw new IllegalStateException("La solicitud ya no está pendiente");
        }
    }

    // ============================================================
    // MAPPER
    // ============================================================

    /**
     * @param mostrarReceptor true → muestra al receptor (para enviadas)
     *                        false → muestra al emisor (para recibidas)
     */
    private SolicitudContactoDTO toDTO(SolicitudContacto s, boolean mostrarReceptor) {
        Usuario u = mostrarReceptor ? s.getReceptor() : s.getEmisor();
        return new SolicitudContactoDTO(
                s.getId(),
                u.getId(),
                u.getNombreUsuario(),
                u.getFotoPerfilUrl(),
                s.getEstado().name(),
                s.getFechaSolicitud()
        );
    }
}