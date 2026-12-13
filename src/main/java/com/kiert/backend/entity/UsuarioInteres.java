package com.kiert.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario_intereses",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_usuario_slug",
                columnNames = {"usuario_id", "categoria_slug"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UsuarioInteres {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "categoria_slug", nullable = false, length = 50)
    private String categoriaSlug;

    @Column(nullable = false)
    @Builder.Default
    private Integer peso = 1;

    @Column(name = "fecha_alta", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime fechaAlta = LocalDateTime.now();

    public UsuarioInteres(Usuario usuario, String categoriaSlug, Integer peso) {
        this.usuario = usuario;
        this.categoriaSlug = categoriaSlug;
        this.peso = (peso == null || peso < 1) ? 1 : Math.min(peso, 3);
        this.fechaAlta = LocalDateTime.now();
    }
}