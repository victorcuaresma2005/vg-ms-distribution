package pe.edu.vallegrande.vgmsorganizations.application.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Configuración de seguridad para WebFlux - TODOS LOS ENDPOINTS PÚBLICOS
 * Sin autenticación JWT - Acceso libre a todos los endpoints
 */
@Configuration
@EnableWebFluxSecurity
@EnableReactiveMethodSecurity // Para habilitar @PreAuthorize
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeExchange(exchanges -> exchanges
                        // TODOS LOS ENDPOINTS SON PÚBLICOS - SIN AUTENTICACIÓN
                        .anyExchange().permitAll())
                // Remover OAuth2 Resource Server - Sin validación JWT
                .build();
    }
}