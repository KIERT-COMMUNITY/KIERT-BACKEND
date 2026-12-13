package com.kiert.backend.features.categoria.controller;

import com.kiert.backend.features.categoria.dto.CategoriaPopular;
import com.kiert.backend.features.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final PostRepository postRepo;



    @GetMapping("/populares")
    @Cacheable(value = "categoriasPopulares", key = "#limit")
    public ResponseEntity<List<CategoriaPopular>> populares(
            @RequestParam(defaultValue = "30") int limit) {
        List<CategoriaPopular> lista = postRepo.findCategoriasPopulares(
                PageRequest.of(0, limit)
        ).stream().map(row ->
                new CategoriaPopular(
                        (String) row[0],
                        ((Number) row[1]).longValue()
                )
        ).toList();
        return ResponseEntity.ok(lista);
    }
}