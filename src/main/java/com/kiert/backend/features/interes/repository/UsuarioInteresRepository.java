package com.kiert.backend.features.interes.repository;

import com.kiert.backend.entity.UsuarioInteres;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UsuarioInteresRepository extends JpaRepository<UsuarioInteres, Long> {

    // ============================================================
    // CONSULTAS BÁSICAS
    // ============================================================

    List<UsuarioInteres> findByUsuarioId(Long usuarioId);

    @Query("SELECT ui.categoriaSlug FROM UsuarioInteres ui WHERE ui.usuario.id = :usuarioId")
    List<String> findSlugsByUsuarioId(@Param("usuarioId") Long usuarioId);

    // ============================================================
    // BORRADOS
    // ============================================================

    @Modifying
    @Query("DELETE FROM UsuarioInteres ui WHERE ui.usuario.id = :usuarioId")
    void deleteByUsuarioId(@Param("usuarioId") Long usuarioId);

    @Modifying
    @Query("""
        DELETE FROM UsuarioInteres ui
        WHERE ui.usuario.id = :usuarioId
          AND ui.categoriaSlug = :slug
        """)
    void deleteByUsuarioIdAndCategoriaSlug(
            @Param("usuarioId") Long usuarioId,
            @Param("slug") String slug
    );

    // ============================================================
    // VERIFICACIONES
    // ============================================================

    @Query("""
        SELECT COUNT(ui) > 0 FROM UsuarioInteres ui
        WHERE ui.usuario.id = :usuarioId
          AND ui.categoriaSlug = :slug
        """)
    boolean existsByUsuarioIdAndSlug(
            @Param("usuarioId") Long usuarioId,
            @Param("slug") String slug
    );

    @Query("SELECT COUNT(ui) FROM UsuarioInteres ui WHERE ui.usuario.id = :usuarioId")
    long countByUsuarioId(@Param("usuarioId") Long usuarioId);
}