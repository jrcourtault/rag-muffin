package fr.drjeanjean.ragmuffin.infra.idp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(String baseUrl, String realm, String adminClientId, String adminClientSecret,
                                 String appClientId, String appRedirectUri, Duration timeout) {
}
