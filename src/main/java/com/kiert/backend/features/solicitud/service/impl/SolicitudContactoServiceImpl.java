// src/main/java/com/kiert/backend/features/solicitud/service/impl/SolicitudContactoServiceImpl.java
package com.kiert.backend.features.solicitud.service.impl;

import com.kiert.backend.entity.SolicitudContacto;
import com.kiert.backend.entity.SolicitudContacto.EstadoSolicitud;
import com.kiert.backend.entity.Usuario;
import com.kiert.backend.features.solicitud.dto.ContactoDTO;
import com.kiert.backend.features.solicitud.dto.SolicitudContactoDTO;
import com.kiert.backend.features.solicitud.repository.SolicitudContactoRepository;
import com.kiert.backend.features.solicitud.service.SolicitudContactoService;
import com.kiert.backend.features.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SolicitudContactoServiceImpl implements SolicitudContactoService {

    private final SolicitudContactoRepository repo;
    private final UsuarioRepository usuarioRepo;

    // ============================================================
    // LISTAR SOLICITUDES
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
    // CREAR SOLICITUD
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
    // ACCIONES SOBRE SOLICITUDES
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
    // CONTACTOS (amigos) — ✅ NUEVO
    // ============================================================

    @Override
    public List<ContactoDTO> listarContactos(Long usuarioId) {
        List<Long> ids = repo.findContactosIds(usuarioId);
        if (ids == null || ids.isEmpty()) return List.of();

        // Cargar usuarios en un mapa para preservar el orden y evitar N+1
        Map<Long, Usuario> porId = usuarioRepo.findAllById(ids)
                .stream()
                .collect(Collectors.toMap(Usuario::getId, Function.identity()));

        return ids.stream()
                .map(porId::get)
                .filter(u -> u != null && !Boolean.TRUE.equals(u.getEliminado()))
                .map(u -> new ContactoDTO(
                        u.getId(),
                        u.getNombreUsuario(),
                        u.getFotoPerfilUrl(),
                        u.getBio(),
                        u.getEnLinea(),
                        null   // fechaContacto: opcional, se puede calcular luego
                ))
                .toList();
    }

    @Override
    public long contarContactos(Long usuarioId) {
        return repo.contarContactos(usuarioId);
    }

    @Override
    @Transactional
    public void eliminarContacto(Long usuarioId, Long otroUsuarioId) {
        if (usuarioId.equals(otroUsuarioId)) {
            throw new IllegalStateException("No puedes eliminarte a ti mismo");
        }
        int borrados = repo.eliminarEntreUsuarios(usuarioId, otroUsuarioId);
        if (borrados == 0) {
            throw new IllegalStateException("No existe una relacion con ese usuario");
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