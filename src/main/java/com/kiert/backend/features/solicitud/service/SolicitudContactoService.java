// src/main/java/com/kiert/backend/features/solicitud/service/SolicitudContactoService.java
package com.kiert.backend.features.solicitud.service;

import com.kiert.backend.features.solicitud.dto.ContactoDTO;
import com.kiert.backend.features.solicitud.dto.SolicitudContactoDTO;
import java.util.List;

public interface SolicitudContactoService {
    List<SolicitudContactoDTO> listarPendientesRecibidas(Long usuarioId);
    List<SolicitudContactoDTO> listarPendientesEnviadas(Long usuarioId);
    long contarPendientesRecibidas(Long usuarioId);
    SolicitudContactoDTO enviarSolicitud(Long emisorId, Long receptorId);
    void aceptarSolicitud(Long solicitudId, Long receptorId);
    void rechazarSolicitud(Long solicitudId, Long receptorId);
    void cancelarSolicitud(Long solicitudId, Long emisorId);
    // Interf
    List<ContactoDTO> listarContactos(Long usuarioId);
    long contarContactos(Long usuarioId);
    void eliminarContacto(Long usuarioId, Long otroUsuarioId);
}