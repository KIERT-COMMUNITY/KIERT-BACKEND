package com.kiert.backend.features.interes.controller;

import com.kiert.backend.features.interes.dto.InteresRequest;
import com.kiert.backend.features.interes.dto.InteresResponse;
import com.kiert.backend.features.interes.service.InteresService;
import com.kiert.backend.security.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios/me/intereses")
@RequiredArgsConstructor
public class InteresController {

    private final InteresService service;
    private final UsuarioActual usuarioActual;

    @GetMapping
    public ResponseEntity<List<InteresResponse>> listar() {
        Long uid = usuarioActual.id();
        return ResponseEntity.ok(service.listar(uid));
    }

    @PutMapping
    public ResponseEntity<List<InteresResponse>> reemplazar(
            @RequestBody InteresRequest req) {
        Long uid = usuarioActual.id();
        return ResponseEntity.ok(service.reemplazar(uid, req.intereses()));
    }

    @PostMapping
    public ResponseEntity<InteresResponse> agregar(@RequestParam String interes) {
        Long uid = usuarioActual.id();
        return ResponseEntity.ok(service.agregar(uid, interes));
    }

    @DeleteMapping
    public ResponseEntity<Void> quitar(@RequestParam String interes) {
        Long uid = usuarioActual.id();
        service.quitar(uid, interes);
        return ResponseEntity.noContent().build();
    }
}