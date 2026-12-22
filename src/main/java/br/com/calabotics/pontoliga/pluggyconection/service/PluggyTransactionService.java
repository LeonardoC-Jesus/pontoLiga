package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.config.PluggyConfig;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyTransactionResponse;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyTransactionsResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Service
public class PluggyTransactionService {
    private final RestClient restClient;
    private final PluggyAuthService authService;

    public PluggyTransactionService(
            PluggyConfig config,
            PluggyAuthService authService
    ) {
        this.authService = authService;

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
}
