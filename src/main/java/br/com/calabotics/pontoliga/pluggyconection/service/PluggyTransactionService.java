package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyTransactionResponse;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyTransactionsResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.URI;

import java.util.ArrayList;
import java.util.List;

@Service
public class PluggyTransactionService {
    private final RestClient restClient;
    private final PluggyAuthService authService;
    private final String baseUrl;

    public PluggyTransactionService(
            PluggyConfig config,
            PluggyAuthService authService
    ) {
        this.authService = authService;
        this.baseUrl = config.baseUrl();

        this.restClient = RestClient.builder()
                .baseUrl(config.baseUrl())
                .build();
    }

    public List<PluggyTransactionResponse> buscarTransacoes(String accountId) {
        List<PluggyTransactionResponse> transacoes = new ArrayList<>();

        String proximaPagina = null;
        boolean primeiraConsulta = true;

        do {
            PluggyTransactionsResponse resposta;

            if (primeiraConsulta) {
                resposta = restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/v2/transactions")
                                .queryParam("accountId", accountId)
                                .build())
                        .header("X-API-KEY", authService.obterApiKey())
                        .retrieve()
                        .body(PluggyTransactionsResponse.class);

                primeiraConsulta = false;

            } else {
                resposta = restClient.get()
                        .uri("/v2/transactions" + proximaPagina)
                        .header("X-API-KEY", authService.obterApiKey())
                        .retrieve()
                        .body(PluggyTransactionsResponse.class);
            }

            if (resposta == null) {
                throw new IllegalStateException(
                        "A Pluggy não retornou uma resposta."
                );
            }

            if (resposta.results() != null) {
                transacoes.addAll(resposta.results());
            }

            proximaPagina = resposta.next();

        } while (proximaPagina != null);

        return transacoes;
    }

    /** Transacoes com o JSON completo da Pluggy (usado pelo modulo financeiro). */
    public List<JsonNode> buscarTransacoesOriginais(String accountId) {
        List<JsonNode> transacoes = new ArrayList<>();
        // "next" ja vem pronto ("?accountId=...&after=...") e codificado: usar como esta
        String consulta = "?accountId=" + accountId;

        while (consulta != null) {
            JsonNode resposta = restClient.get()
                    .uri(URI.create(baseUrl + "/v2/transactions" + consulta))
                    .header("X-API-KEY", authService.obterApiKey())
                    .retrieve()
                    .body(JsonNode.class);

            if (resposta == null) {
                throw new IllegalStateException("A Pluggy não retornou uma resposta.");
            }
            resposta.path("results").forEach(transacoes::add);
            consulta = resposta.path("next").isString() ? resposta.path("next").asString() : null;
        }
        return transacoes;
    }
}
