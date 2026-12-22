package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyConnectResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class PluggyConnectService {

    private final PluggyAuthService authService;
    private final RestClient restClient;

    public PluggyConnectService(PluggyAuthService authService, PluggyConfig config) {
        this.authService = authService;
        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .build();
    }

    public String gerarConnectToken() {
        String apiKey = authService.obterApiKey();

        PluggyConnectResponse resposta = restClient.post()
                .uri("/connect_token")
                .header("X-API-KEY", apiKey)
                .body(Map.of())
                .retrieve()
                .body(PluggyConnectResponse.class);

        if (resposta == null || resposta.accessToken() == null) {
            throw new IllegalStateException(
                    "A Pluggy não retornou o Connect Token."
            );
        }

        return resposta.accessToken();
    }
}
