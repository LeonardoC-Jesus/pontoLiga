package br.com.calabotics.pontoliga.pluggyconection.service;


import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAuthRequest;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAuthResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.Instant;

@Service
public class PluggyAuthService {
    private final PluggyConfig config;
    private final RestClient restClient;

    private String apiKey;
    private Instant validadeApiKey;

    public PluggyAuthService(PluggyConfig config) {
        this.config = config;
        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .build();
    }

    public synchronized String obterApiKey() {
        if (apiKey != null && validadeApiKey != null && Instant.now().isBefore(validadeApiKey)) {
            return apiKey;
        }

        PluggyAuthResponse resposta = restClient.post()
                .uri("/auth")
                .body(new PluggyAuthRequest(
                        config.clientId(),
                        config.clientSecret()
                ))
                .retrieve()
                .body(PluggyAuthResponse.class);

        if (resposta == null || resposta.apiKey() == null) {
            throw new IllegalStateException("A Pluggy não retornou uma API Key");
        }

        this.apiKey = resposta.apiKey();
        this.validadeApiKey = Instant.now()
                .plus(Duration.ofHours(2))
                .minus(Duration.ofMinutes(5));

        return apiKey;
    }
}
