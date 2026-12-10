// src/main/java/com/kiert/backend/entity/RecursoBiblioteca.java
package com.kiert.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "recursos_biblioteca",
        indexes = {
                @Index(name = "idx_categoria", columnList = "categoria"),
                @Index(name = "idx_destacado", columnList = "destacado"),
                @Index(name = "idx_activo", columnList = "activo"),
                @Index(name = "idx_usuario_id", columnList = "usuario_id"),
                @Index(name = "idx_es_usuario", columnList = "es_usuario"),
                @Index(name = "idx_usuario_fecha", columnList = "usuario_id, fecha_agregado"),
                @Index(name = "idx_es_repositorio", columnList = "es_repositorio"),
                @Index(name = "idx_repo_owner_name", columnList = "repo_owner, repo_name")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecursoBiblioteca {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    @JsonIgnore
    private Usuario usuario;

    @Column(name = "es_usuario", nullable = false)
    @Builder.Default
    private Boolean esUsuario = false;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false, length = 1000)
    private String url;

    @Column(nullable = false, length = 50)
    private String categoria;

    @Column(length = 100)
    private String subcategoria;

    @Column(length = 500)
    private String imagen;

    @Column(length = 150)
    private String autor;

    @Column(length = 150)
    private String plataforma;

    @Column(length = 80)
    private String duracion;

    @Column(length = 30)
    private String nivel;

    @Column(name = "destacado")
    @Builder.Default
    private Boolean destacado = false;

    @Column(name = "activo")
    @Builder.Default
    private Boolean activo = true;

    @CreationTimestamp
    @Column(name = "fecha_agregado", nullable = false, updatable = false)
    private Instant fechaAgregado;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion")
    private Instant fechaActualizacion;

    @Column(length = 1000)
    private String tags;

    // ============================================================
    // CAMPOS REPOSITORIO GITHUB (ESTOS FALTABAN)
    // ============================================================

    @Column(name = "es_repositorio", nullable = false)
    @Builder.Default
    private Boolean esRepositorio = false;

    @Column(name = "repo_owner", length = 150)
    private String repoOwner;

    @Column(name = "repo_name", length = 150)
    private String repoName;

    @Column(name = "repo_lenguaje", length = 50)
    private String repoLenguaje;

    @Column(name = "repo_estrellas")
    private Integer repoEstrellas;

    @Column(name = "repo_forks")
    private Integer repoForks;

    @Column(name = "repo_actualizado")
    private Instant repoActualizado;

    // ============================================================
    // MÉTODOS AUXILIARES
    // ============================================================

    @Transient
    public boolean perteneceA(Long usuarioId) {
        return usuario != null && usuario.getId() != null && usuario.getId().equals(usuarioId);
    }

    @Transient
    public boolean esEditablePor(Long usuarioId) {
        return Boolean.TRUE.equals(esUsuario) && perteneceA(usuarioId);
    }
}