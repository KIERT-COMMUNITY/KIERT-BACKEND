// src/main/java/com/kiert/backend/features/post/service/PostService.java
package com.kiert.backend.features.post.service;

import com.kiert.backend.entity.*;
import com.kiert.backend.exception.AccesoDenegadoException;
import com.kiert.backend.exception.BadRequestException;
import com.kiert.backend.exception.RecursoNoEncontradoException;
import com.kiert.backend.features.comentarios.dto.ComentarioDTO;
import com.kiert.backend.features.post.dto.CrearPostDTO;
import com.kiert.backend.features.post.dto.PostDTO;
import com.kiert.backend.mapper.PostMapper;
import com.kiert.backend.features.comentarios.repository.ComentarioRepository;
import com.kiert.backend.features.post.repository.PostRepository;
import com.kiert.backend.features.usuario.repository.UsuarioRepository;
import com.kiert.backend.features.cloudinary.service.CloudinaryService;
import com.kiert.backend.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final ComentarioRepository comentarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final PostMapper postMapper;
    private final CloudinaryService cloudinaryService;

    private static final String CACHE_POSTS = "posts";
    private static final String CACHE_POST = "post";
    private static final String CACHE_COMMENTS = "comments";
    private static final String CACHE_CATEGORIAS_POPULARES = "categoriasPopulares";
    private static final String CACHE_FEED_INTERESES = "feedIntereses";

    private static final int MAX_TITULO = 200;
    private static final int MAX_DESCRIPCION = 5000;
    private static final int MAX_COMENTARIO = 2000;
    private static final int MAX_ARCHIVOS = 5;
    private static final long MAX_TOTAL_ARCHIVOS = 30L * 1024L * 1024L;

    private static final Set<String> MOTIVOS_SENSIBILIDAD_VALIDOS =
            Set.of("nsfw", "violencia", "spoiler", "sangre", "otro");

    // ============================================================
    // LISTAR
    // ============================================================
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_POSTS, key = "'all'")
    public List<PostDTO> listar() {
        log.debug("[DB] Listando posts");
        List<Post> posts = postRepository.findAllActiveOrderByFechaCreacionDesc();
        return posts.stream()
                .map(postMapper::aDTO)
                .toList();
    }

    // ============================================================
    // FEED POR INTERESES
    // ============================================================
    @Transactional(readOnly = true)
    @Cacheable(
            value = CACHE_FEED_INTERESES,
            key = "#usuarioId + '-p' + #page + '-s' + #size",
            unless = "#usuarioId == null"
    )
    public List<PostDTO> feedByIntereses(Long usuarioId, int page, int size) {
        if (usuarioId == null) {
            return listar();
        }
        log.debug("[DB] Feed por intereses para usuario {} (page={}, size={})",
                usuarioId, page, size);

        PageRequest pageable = PageRequest.of(page, size);
        List<Post> posts = postRepository.findFeedByIntereses(usuarioId, pageable);
        return posts.stream()
                .map(postMapper::aDTO)
                .toList();
    }

    // ============================================================
    // 🔧 TEMPORAL: para normalizar categorías viejas
    //     Borrar después de usar
    // ============================================================
    @Transactional(readOnly = true)
    public List<Post> listarTodosParaNormalizar() {
        return postRepository.findAll();
    }

    @Transactional
    public Post guardarPost(Post post) {
        return postRepository.save(post);
    }

    // ============================================================
    // OBTENER POR ID
    // ============================================================
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_POST, key = "#id")
    public PostDTO obtenerPorId(Long id) {
        log.debug("[DB] Obteniendo post {}", id);

        if (id == null) {
            throw new BadRequestException("ID requerido");
        }

        Post post = postRepository.findActiveById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontro la publicacion"));

        return postMapper.aDTO(post);
    }

    // ============================================================
    // CREAR POST
    // ============================================================
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_POSTS, allEntries = true),
            @CacheEvict(value = CACHE_POST, allEntries = true),
            @CacheEvict(value = CACHE_CATEGORIAS_POPULARES, allEntries = true),
            @CacheEvict(value = CACHE_FEED_INTERESES, allEntries = true)
    })
    public PostDTO crear(Long autorId, CrearPostDTO datos, List<MultipartFile> archivos) {
        log.info("Creando post para usuario {}", autorId);

        if (autorId == null) {
            throw new BadRequestException("Usuario requerido");
        }
        if (datos == null) {
            throw new BadRequestException("Datos requeridos");
        }
        if (datos.titulo() == null || datos.titulo().isBlank()) {
            throw new BadRequestException("El titulo es obligatorio");
        }
        if (datos.titulo().length() > MAX_TITULO) {
            throw new BadRequestException("El titulo es demasiado largo");
        }
        if (datos.descripcion() != null && datos.descripcion().length() > MAX_DESCRIPCION) {
            throw new BadRequestException("La descripcion es demasiado larga");
        }
        if (archivos != null && archivos.size() > MAX_ARCHIVOS) {
            throw new BadRequestException("Solo se permiten " + MAX_ARCHIVOS + " archivos");
        }

        String link = datos.link();
        if (link != null && !link.isBlank()) {
            String linkLower = link.trim().toLowerCase(Locale.ROOT);
            if (!linkLower.startsWith("http://") && !linkLower.startsWith("https://")) {
                throw new BadRequestException("El enlace debe empezar por http:// o https://");
            }
        }

        List<MultipartFile> archivosValidos = (archivos != null)
                ? archivos.stream()
                  .filter(a -> a != null && !a.isEmpty() && a.getSize() > 0)
                  .toList()
                : List.of();

        long totalBytes = archivosValidos.stream().mapToLong(MultipartFile::getSize).sum();
        if (totalBytes > MAX_TOTAL_ARCHIVOS) {
            throw new BadRequestException("Los archivos no pueden superar 30 MB en total");
        }

        Usuario autor = usuarioRepository.findById(autorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        // ✅ Normalizar categoría con SlugUtils
        String categoriaRaw = datos.categoria() != null ? datos.categoria() : "otro";
        String categoriaUsuario = SlugUtils.normalizarYValidar(categoriaRaw);
        if (categoriaUsuario == null) {
            throw new BadRequestException(
                    "Categoría inválida: debe tener entre 2 y 50 caracteres alfanuméricos");
        }

        boolean esAnonimo = Boolean.TRUE.equals(datos.esAnonimo());
        boolean esSensible = Boolean.TRUE.equals(datos.esSensible());
        String motivoSensibilidad = resolverMotivoSensibilidad(
                esSensible, datos.motivoSensibilidad());

        Post post = Post.builder()
                .autor(autor)
                .titulo(datos.titulo().trim())
                .categoria(categoriaUsuario)
                .descripcion(datos.descripcion())
                .eliminado(false)
                .esAnonimo(esAnonimo)
                .esSensible(esSensible)
                .motivoSensibilidad(motivoSensibilidad)
                .fechaCreacion(Instant.now())
                .build();

        if (link != null && !link.isBlank()) {
            Adjunto adjunto = Adjunto.builder()
                    .post(post)
                    .tipo("link")
                    .nombre("Enlace externo")
                    .url(link.trim())
                    .build();
            post.getAdjuntos().add(adjunto);
        }

        int subidosOk = 0;
        int fallidos = 0;

        if (!archivosValidos.isEmpty()) {
            log.info("Subiendo {} archivo(s) a Cloudinary", archivosValidos.size());

            for (MultipartFile archivo : archivosValidos) {
                try {
                    String url;
                    String tipo;
                    String carpeta = "posts";
                    Integer duracionSegundos = null;
                    String formato = cloudinaryService.getFormato(archivo.getContentType());

                    if (cloudinaryService.esVideo(archivo)) {
                        Map<String, Object> result = cloudinaryService.subirVideo(archivo, carpeta + "/videos");
                        url = result.get("secure_url").toString();
                        tipo = "video";
                        if (result.containsKey("duration")) {
                            duracionSegundos = ((Number) result.get("duration")).intValue();
                        }
                    } else if (cloudinaryService.esGif(archivo)) {
                        url = cloudinaryService.subirGif(archivo, carpeta + "/gifs");
                        tipo = "gif";
                    } else if (cloudinaryService.esImagen(archivo)) {
                        url = cloudinaryService.subirImagen(archivo, carpeta + "/imagenes");
                        tipo = "imagen";
                    } else {
                        url = cloudinaryService.subirArchivo(archivo, carpeta + "/archivos");
                        tipo = "archivo";
                    }

                    if (url == null || url.isBlank()) {
                        throw new RuntimeException("Cloudinary devolvio URL vacia");
                    }

                    Adjunto adjunto = Adjunto.builder()
                            .post(post)
                            .tipo(tipo)
                            .nombre(archivo.getOriginalFilename())
                            .url(url)
                            .pesoKb((int) (archivo.getSize() / 1024))
                            .formato(formato)
                            .duracionSegundos(duracionSegundos)
                            .build();

                    post.getAdjuntos().add(adjunto);
                    subidosOk++;

                } catch (Exception e) {
                    fallidos++;
                    log.warn("Error al subir '{}': {}",
                            archivo.getOriginalFilename(), e.getMessage());

                    if (subidosOk == 0 && fallidos == archivosValidos.size()) {
                        throw new BadRequestException(
                                "No se pudo subir ningun archivo. Intenta de nuevo.");
                    }
                }
            }
        }

        post = postRepository.save(post);
        postRepository.flush();

        if (post.getId() == null) {
            throw new RuntimeException("Error interno: el post no obtuvo ID");
        }

        log.info("Post creado: id={}, anonimo={}, sensible={}, motivo={}, adjuntos={}",
                post.getId(), esAnonimo, esSensible, motivoSensibilidad,
                post.getAdjuntos().size());

        return postMapper.aDTO(post);
    }

    private String resolverMotivoSensibilidad(boolean esSensible, String motivoRaw) {
        if (!esSensible) {
            return null;
        }
        if (motivoRaw == null || motivoRaw.isBlank()) {
            return "otro";
        }
        String motivo = motivoRaw.trim().toLowerCase(Locale.ROOT);
        if (!MOTIVOS_SENSIBILIDAD_VALIDOS.contains(motivo)) {
            throw new BadRequestException(
                    "Motivo de sensibilidad invalido. Valores permitidos: "
                            + MOTIVOS_SENSIBILIDAD_VALIDOS);
        }
        return motivo;
    }

    // ============================================================
    // LISTAR COMENTARIOS
    // ============================================================
    @Transactional(readOnly = true)
    @Cacheable(value = CACHE_COMMENTS, key = "#postId")
    public List<ComentarioDTO> listarComentarios(Long postId) {
        log.debug("[DB] Listando comentarios del post {}", postId);

        if (!postRepository.existsActiveById(postId)) {
            throw new RecursoNoEncontradoException("No se encontro la publicacion");
        }

        return comentarioRepository.findByPostIdAndEliminadoFalseOrderByFechaCreacionAsc(postId)
                .stream()
                .map(postMapper::aDTO)
                .toList();
    }

    // ============================================================
    // COMENTAR
    // ============================================================
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_COMMENTS, key = "#postId"),
            @CacheEvict(value = CACHE_POST, key = "#postId"),
            @CacheEvict(value = CACHE_POSTS, allEntries = true),
            @CacheEvict(value = CACHE_FEED_INTERESES, allEntries = true)
    })
    public ComentarioDTO comentar(Long postId, Long autorId, String contenido) {
        log.info("Comentando en post {} por usuario {}", postId, autorId);

        if (contenido == null || contenido.isBlank()) {
            throw new BadRequestException("El comentario no puede estar vacio");
        }
        if (contenido.length() > MAX_COMENTARIO) {
            throw new BadRequestException("El comentario es demasiado largo");
        }

        Post post = postRepository.findActiveById(postId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontro la publicacion"));

        if (post.isEliminado()) {
            throw new BadRequestException("La publicacion ya no esta disponible");
        }

        Usuario autor = usuarioRepository.findById(autorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        Comentario comentario = Comentario.builder()
                .post(post)
                .autor(autor)
                .contenido(contenido.trim())
                .eliminado(false)
                .build();

        comentario = comentarioRepository.save(comentario);
        return postMapper.aDTO(comentario);
    }

    // ============================================================
    // ELIMINAR POST (CON LIMPIEZA DE CLOUDINARY)
    // ============================================================
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CACHE_POSTS, allEntries = true),
            @CacheEvict(value = CACHE_POST, key = "#postId"),
            @CacheEvict(value = CACHE_COMMENTS, key = "#postId"),
            @CacheEvict(value = CACHE_CATEGORIAS_POPULARES, allEntries = true),
            @CacheEvict(value = CACHE_FEED_INTERESES, allEntries = true)
    })
    public void eliminarPost(Long postId, Long autorId) {
        log.info("Eliminando post {} por usuario {}", postId, autorId);

        if (postId == null || autorId == null) {
            throw new BadRequestException("Parametros invalidos");
        }

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontro la publicacion"));

        if (post.getAutor() == null || !post.getAutor().getId().equals(autorId)) {
            throw new AccesoDenegadoException("No tienes permiso para eliminar esta publicacion");
        }

        if (post.isEliminado()) {
            log.info("Post {} ya estaba eliminado, no se hace nada", postId);
            return;
        }

        List<String> urlsABorrar = new ArrayList<>();

        if (post.getAdjuntos() != null && !post.getAdjuntos().isEmpty()) {
            for (Adjunto adjunto : post.getAdjuntos()) {
                if (adjunto.getUrl() != null && !adjunto.getUrl().isBlank()) {
                    urlsABorrar.add(adjunto.getUrl());
                }
            }
        }

        post.setEliminado(true);
        post.setFechaEliminacion(Instant.now());
        postRepository.save(post);
        log.info("Post {} marcado como eliminado en BD", postId);

        if (!urlsABorrar.isEmpty()) {
            log.info("Eliminando {} archivo(s) de Cloudinary para el post {}",
                    urlsABorrar.size(), postId);

            for (String url : urlsABorrar) {
                try {
                    cloudinaryService.eliminarArchivoPorUrl(url);
                    log.info("Archivo eliminado de Cloudinary: {}", url);
                } catch (Exception e) {
                    log.warn("No se pudo eliminar de Cloudinary el archivo {}: {}",
                            url, e.getMessage());
                }
            }
        } else {
            log.info("Post {} no tiene adjuntos que eliminar de Cloudinary", postId);
        }

        log.info("Post {} eliminado y adjuntos limpiados de Cloudinary", postId);
    }
}