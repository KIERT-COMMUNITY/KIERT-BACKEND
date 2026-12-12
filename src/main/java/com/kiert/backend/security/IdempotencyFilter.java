package com.kiert.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    // Caché en memoria para guardar las llaves de peticiones recientes
    private final Map<String, Long> processedKeys = new ConcurrentHashMap<>();

    // Tiempo de vida de la llave (15 segundos es suficiente para evitar el doble clic)
    private static final long TTL_MS = 15_000;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Solo aplicar a peticiones POST en la ruta de publicaciones
        if ("POST".equalsIgnoreCase(request.getMethod()) && request.getRequestURI().contains("/api/publicaciones")) {

            // Buscar la llave en los headers (que enviaremos desde Angular)
            String idempotencyKey = request.getHeader("X-Idempotency-Key");

            if (idempotencyKey != null && !idempotencyKey.isBlank()) {
                long now = System.currentTimeMillis();

                // Limpiar llaves antiguas para no consumir memoria
                processedKeys.entrySet().removeIf(entry -> now - entry.getValue() > TTL_MS);

                // Si la llave ya existe, bloqueamos la petición
                if (processedKeys.containsKey(idempotencyKey)) {
                    response.setStatus(HttpServletResponse.SC_CONFLICT); // 409
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write("{\"mensaje\": \"Tu publicación ya está siendo procesada. Por favor, espera.\"}");
                    return; // Cortamos la ejecución aquí
                }

                // Guardar la llave para que la siguiente petición sea bloqueada
                processedKeys.put(idempotencyKey, now);
            }
        }

        // Continuar con la cadena de filtros
        filterChain.doFilter(request, response);
    }
}