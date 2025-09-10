package pe.edu.vallegrande.vgmsorganizations.application.config;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

/**
 * Configuración de WebClient para comunicación con otros microservicios
 */
@Configuration
public class WebClientConfig {

    @Value("${microservices.users.base-url}")
    private String msUsersBaseUrl;

    @Value("${microservices.users.timeout:10000}")
    private int timeout;

    @Bean("msUsersWebClient")
    public WebClient msUsersWebClient() {
        // Configuración del connection provider para optimizar conexiones
        ConnectionProvider connectionProvider = ConnectionProvider.builder("msUsers")
                .maxConnections(50)
                .maxIdleTime(Duration.ofSeconds(30))
                .maxLifeTime(Duration.ofMinutes(5))
                .pendingAcquireTimeout(Duration.ofSeconds(60))
                .evictInBackground(Duration.ofSeconds(120))
                .build();

        // Configuración del HttpClient con timeouts y redirecciones
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .responseTimeout(Duration.ofMillis(timeout))
                .followRedirect(true) // CRÍTICO: maneja redirecciones HTTP->HTTPS
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeout);

        return WebClient.builder()
                .baseUrl(msUsersBaseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024)) // 1MB
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("Accept", "application/json")
                .defaultHeader("User-Agent", "vg-ms-organizations/1.0")
                .build();
    }
}