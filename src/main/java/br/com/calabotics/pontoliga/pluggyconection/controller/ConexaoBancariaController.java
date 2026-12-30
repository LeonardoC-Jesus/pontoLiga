package br.com.calabotics.pontoliga.pluggyconection.controller;

import br.com.calabotics.pontoliga.pluggyconection.dto.ConexaoRequest;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAccountsResponse;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyTransactionResponse;
import br.com.calabotics.pontoliga.pluggyconection.entity.ConexaoBancaria;
import br.com.calabotics.pontoliga.pluggyconection.service.ConexaoBancariaService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyAccountService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyItemService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyTransactionService;
import br.com.calabotics.pontoliga.service.ImportacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/conexao-bancaria")
public class ConexaoBancariaController {
    private final ConexaoBancariaService conexaoService;
    private final PluggyItemService pluggyItemService;
    private final PluggyAccountService accountService;
    private final PluggyTransactionService transactionService;
    private final ImportacaoService importacaoService;

    @GetMapping("/contas")
    public PluggyAccountsResponse buscarContas() {
        var conexao = conexaoService.buscarConexao()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nenhuma conexão bancária cadastrada."
                ));
        return accountService.buscarContas(conexao.getItemId());
    }

    @PostMapping("/sincronizar")
    public ImportacaoService.Resultado sincronizar(@RequestParam String accountId) {
        var conexao = conexaoService.buscarConexao()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Nenhuma conexão bancária cadastrada."
                ));

        var contasPluggy = accountService.buscarContas(conexao.getItemId());

        boolean contaValida = contasPluggy.results() != null
                && contasPluggy.results().stream()
                .anyMatch(conta -> conta.id().equals(accountId));

        if (!contaValida) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A conta informada não pertence à conexão cadastrada."
            );
        }

        List<JsonNode> transacoes = transactionService.buscarTransacoesOriginais(accountId);

        return importacaoService.importar(accountId, transacoes);
    }

    @PostMapping
    public ConexaoBancaria registrar(@RequestBody ConexaoRequest request) {
        var item = pluggyItemService.buscarItem(request.itemId());

        ConexaoBancaria conexao = ConexaoBancaria.builder()
                .itemId(item.id())
                .instituicao(item.connector().name())
                .status(item.status())
                .dataConexao(LocalDateTime.now())
                .build();

        return conexaoService.salvar(conexao);
    }
}
