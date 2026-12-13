package com.kiert.backend.features.interes.service;

import com.kiert.backend.entity.Usuario;
import com.kiert.backend.entity.UsuarioInteres;
import com.kiert.backend.features.interes.dto.InteresResponse;
import com.kiert.backend.features.interes.repository.UsuarioInteresRepository;
import com.kiert.backend.features.usuario.repository.UsuarioRepository;
import com.kiert.backend.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class InteresService {

    private final UsuarioInteresRepository interesRepo;
    private final UsuarioRepository usuarioRepo;

    private static final int MAX_INTERESES = 50;

    // ============================================================
    // LISTAR
    // ============================================================
    @Transactional(readOnly = true)
    public List<InteresResponse> listar(Long usuarioId) {
        if (usuarioId == null) return List.of();

        return interesRepo.findByUsuarioId(usuarioId).stream()
                .map(ui -> new InteresResponse(ui.getCategoriaSlug(), ui.getPeso()))
                .toList();
    }

    // ============================================================
    // REEMPLAZAR (PUT)
    // ============================================================
    @Transactional
    public List<InteresResponse> reemplazar(Long usuarioId, List<String> rawIntereses) {
        if (usuarioId == null) {
            throw new IllegalArgumentException("Usuario requerido");
        }

        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Borrar anteriores
        interesRepo.deleteByUsuarioId(usuarioId);

        if (rawIntereses == null || rawIntereses.isEmpty()) {
            log.info("Usuario {} dejó su lista de intereses vacía", usuarioId);
            return List.of();
        }

        if (rawIntereses.size() > MAX_INTERESES) {
            throw new IllegalArgumentException(
                    "Máximo " + MAX_INTERESES + " intereses por usuario");
        }

        // Normalizar, deduplicar (conserva orden de inserción), validar
        Set<String> slugs = new LinkedHashSet<>();
        int ignorados = 0;

        for (String raw : rawIntereses) {
            String slug = SlugUtils.normalizarYValidar(raw);
            if (slug == null) {
                ignorados++;
                log.debug("Interés ignorado (inválido): '{}'", raw);
                continue;
            }
            slugs.add(slug);
        }

        if (slugs.isEmpty()) {
            log.warn("Usuario {} envió solo intereses inválidos (ignorados: {})",
                    usuarioId, ignorados);
            return List.of();
        }

        // Guardar
        List<UsuarioInteres> nuevos = new ArrayList<>(slugs.size());
        for (String slug : slugs) {
            nuevos.add(new UsuarioInteres(usuario, slug, 1));
        }
        interesRepo.saveAll(nuevos);

        log.info("Usuario {} guardó {} intereses ({} ignorados)",
                usuarioId, nuevos.size(), ignorados);

        return listar(usuarioId);
    }

    // ============================================================
    // AGREGAR UNO SOLO (PATCH opcional)
    // ============================================================
    @Transactional
    public InteresResponse agregar(Long usuarioId, String rawInteres) {
        String slug = SlugUtils.normalizarYValidar(rawInteres);
        if (slug == null) {
            throw new IllegalArgumentException("Interés inválido (2-50 caracteres)");
        }

        Usuario usuario = usuarioRepo.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        boolean yaExiste = interesRepo.findByUsuarioId(usuarioId).stream()
                .anyMatch(ui -> ui.getCategoriaSlug().equals(slug));
        if (yaExiste) {
            return new InteresResponse(slug, 1);
        }

        long total = interesRepo.findByUsuarioId(usuarioId).size();
        if (total >= MAX_INTERESES) {
            throw new IllegalArgumentException(
                    "Ya tienes el máximo de intereses (" + MAX_INTERESES + ")");
        }

        interesRepo.save(new UsuarioInteres(usuario, slug, 1));
        return new InteresResponse(slug, 1);
    }

    // ============================================================
    // QUITAR UNO SOLO (PATCH opcional)
    // ============================================================
    @Transactional
    public void quitar(Long usuarioId, String rawInteres) {
        String slug = SlugUtils.normalizarYValidar(rawInteres);
        if (slug == null) return;

        interesRepo.deleteByUsuarioIdAndCategoriaSlug(usuarioId, slug);
    }

    // ============================================================
    // HELPERS INTERNOS (opcional, para el feed)
    // ============================================================
    @Transactional(readOnly = true)
    public List<String> slugsDe(Long usuarioId) {
        if (usuarioId == null) return List.of();
        return interesRepo.findSlugsByUsuarioId(usuarioId);
    }
}