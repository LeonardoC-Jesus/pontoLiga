package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PluggyItemService {

    private final RestClient restClient;
    private final PluggyAuthService authService;

    public PluggyItemService(PluggyConfig config, PluggyAuthService authService) {

        this.authService = authService;

        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .build();
    }

    public PluggyItemResponse buscarItem(String itemId) {
        return restClient.get()
                .uri("/items/{id}", itemId)
                .header("X-API-KEY", authService.obterApiKey())
                .retrieve()
                .body(PluggyItemResponse.class);
    }
}
