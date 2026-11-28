package com.facturadian.infrastructure.config;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Dirección pública de la app para armar enlaces de correo. Nunca se toma del encabezado Host de la petición
 * (se podría falsificar para enviar el enlace a otro sitio).
 */
@ApplicationScoped
public class PublicUrlProvider {

    @ConfigProperty(name = "quarkus.http.host", defaultValue = "localhost")
    String host;

    @ConfigProperty(name = "quarkus.http.port", defaultValue = "8080")
    int httpPort;

    @ConfigProperty(name = "quarkus.http.ssl-port", defaultValue = "8443")
    int sslPort;

    @ConfigProperty(name = "quarkus.http.ssl.certificate.key-store-file")
    Optional<String> keyStoreFile;

    @ConfigProperty(name = "app.lan-ip")
    Optional<String> lanIp;

    @ConfigProperty(name = "app.public-base-url")
    Optional<String> publicBaseUrl;

    public String baseUrl() {
        if (publicBaseUrl.isPresent() && !publicBaseUrl.get().isBlank()) {
            String url = publicBaseUrl.get().trim();
            return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        }
        boolean loopback = host == null || "127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host) || "::1".equals(host);
        if (keyStoreFile.isPresent() && !loopback) {
            String ip = lanIp.filter(s -> !s.isBlank()).or(LanAddress::find).orElse(null);
            if (ip != null) {
                return "https://" + ip + ":" + sslPort;
            }
        }
        return "http://localhost:" + httpPort;
    }
}