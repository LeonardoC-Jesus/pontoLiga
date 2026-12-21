package br.com.calabotics.pontoliga.pluggyconection;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "pluggy")
public record PluggyConfig (
        String clientId,
        String clientSecret,
        String baseUrl
) {

}
