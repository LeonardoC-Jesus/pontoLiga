package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAccountResponse;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAccountsResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PluggyAccountService {
    private final RestClient restClient;
    private final PluggyAuthService authService;

    public PluggyAccountService(PluggyConfig config, PluggyAuthService authService) {
        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .build();
        this.authService = authService;
    }

    public PluggyAccountsResponse buscarContas(String itemId){
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/accounts")
                        .queryParam("itemId", itemId)
                        .queryParam("type", "BANK")
                        .build())
                .header("X-API-KEY", authService.obterApiKey())
                .retrieve()
                .body(PluggyAccountsResponse.class);
    }
}
