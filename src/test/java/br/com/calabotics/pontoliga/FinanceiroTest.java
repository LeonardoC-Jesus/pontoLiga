package br.com.calabotics.pontoliga;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.calabotics.pontoliga.service.ImportacaoService;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAccountResponse;
import br.com.calabotics.pontoliga.pluggyconection.dto.PluggyAccountsResponse;
import br.com.calabotics.pontoliga.pluggyconection.entity.ConexaoBancaria;
import br.com.calabotics.pontoliga.pluggyconection.service.ConexaoBancariaService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyAccountService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyAuthService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyConnectService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyTransactionService;
import org.mockito.Mockito;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** Precisa de um PostgreSQL de TESTE: as tabelas sao esvaziadas a cada teste. */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
@TestPropertySource(properties = {
        "spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/stb_teste}",
        "app.rfid.api-key=chave-somente-para-testes",
        "app.admin.password=senha-somente-para-testes",
        "pluggy.client-id=teste",
        "pluggy.client-secret=teste"
})
class FinanceiroTest {
    @Autowired ImportacaoService importacao;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    // A Pluggy e simulada: os testes nao usam internet nem chaves reais
    @MockitoBean PluggyAuthService autenticacao;
    @MockitoBean PluggyConnectService conexaoPluggy;
    @MockitoBean ConexaoBancariaService conexoes;
    @MockitoBean PluggyAccountService contasPluggy;
    @MockitoBean PluggyTransactionService transacoesPluggy;

    @BeforeEach
    void limpar() {
        jdbc.execute("TRUNCATE transacoes_originais, transacoes, contas_bancarias RESTART IDENTITY");
    }

    private static List<JsonNode> tx(String id, String tipo, String valor, String status, String providerId)
            throws Exception {
        return List.of(JsonMapper.builder().build().readTree("""
                {"id":"%s","type":"%s","amount":%s,"status":"%s","providerId":%s,
                 "date":"2026-12-10T00:00:00.000Z","description":"  PIX   teste ","currencyCode":"BRL"}
                """.formatted(id, tipo, valor, status, providerId == null ? "null" : "\"" + providerId + "\"")));
    }

    @Test
    void naoDuplicaEAtualizaStatusGuardandoHistorico() throws Exception {
        assertEquals(1, importacao.importar("conta1", tx("a", "CREDIT", "100.50", "PENDING", null)).novas());
        assertEquals(1, importacao.importar("conta1", tx("a", "CREDIT", "100.50", "PENDING", null)).inalteradas());
        assertEquals(1, importacao.importar("conta1", tx("a", "CREDIT", "100.50", "POSTED", null)).atualizadas());
        assertEquals(1, contar("transacoes"));
        assertEquals(2, contar("transacoes_originais"));
    }

    @Test
    void reconexaoNaoDuplicaComOuSemProviderId() throws Exception {
        importacao.importar("conta1", tx("a", "CREDIT", "10", "POSTED", "banco-1"));
        importacao.importar("conta1", tx("b", "DEBIT", "20", "POSTED", null));
        importacao.importar("conta2", tx("c", "CREDIT", "10", "POSTED", "banco-1"));
        importacao.importar("conta2", tx("d", "DEBIT", "20", "POSTED", null));
        assertEquals(2, contar("transacoes"));
    }

    @Test
    void duasIguaisNaMesmaContaContinuamSendoDuas() throws Exception {
        importacao.importar("conta1", tx("a", "DEBIT", "5", "POSTED", null));
        importacao.importar("conta1", tx("b", "DEBIT", "5", "POSTED", null));
        assertEquals(2, contar("transacoes"));
    }

    @Test
    void resumoListagemERemocao() throws Exception {
        importacao.importar("conta1", tx("a", "CREDIT", "100", "POSTED", null));
        importacao.importar("conta1", tx("b", "DEBIT", "-30", "POSTED", null));
        importacao.importar("conta1", tx("c", "DEBIT", "7", "PENDING", null));

        mvc.perform(get("/api/financeiro/resumo?de=2026-12-10&ate=2026-12-10"))
                .andExpect(jsonPath("$.entradas").value(100.00))
                .andExpect(jsonPath("$.saidas").value(30.00))
                .andExpect(jsonPath("$.resultado").value(70.00))
                .andExpect(jsonPath("$.saidasPendentes").value(7.00));
        mvc.perform(get("/api/financeiro/saidas"))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.itens[0].descricao").value("PIX teste"));

        importacao.remover(List.of("b"));
        mvc.perform(get("/api/financeiro/saidas")).andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void recusaEntradasInvalidasEEscrita() throws Exception {
        mvc.perform(get("/api/financeiro/movimentacoes?tamanho=1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/financeiro/movimentacoes/999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/financeiro/movimentacoes").with(csrf())).andExpect(status().isMethodNotAllowed());
    }

    @Test
    @org.springframework.security.test.context.support.WithAnonymousUser
    void semLoginNaoConsulta() throws Exception {
        mvc.perform(get("/api/financeiro/resumo")).andExpect(status().isUnauthorized());
    }

    @Test
    void importaOModeloEnviadoPelaIntegracao() throws Exception {
        var json = JsonMapper.builder().build().readTree("""
                {"id":"db1e3fe7-6082-44c0-a282-bc1d2ee053c7","description":"Pagamento de boleto",
                 "descriptionRaw":"Pagamento de boleto","currencyCode":"BRL","amount":-100,
                 "date":"2026-12-19T13:51:52.615Z","balance":null,"category":null,
                 "accountId":"79e5cc07-56e5-4521-a206-43be239e3647","type":"DEBIT","status":"POSTED",
                 "providerId":null,"providerCode":null}
                """);
        importacao.importar(json.get("accountId").asString(), List.of(json));

        mvc.perform(get("/api/financeiro/saidas"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].valor").value(100.00))
                .andExpect(jsonPath("$.itens[0].data").value("2026-12-19"))
                .andExpect(jsonPath("$.itens[0].status").value("EFETIVADA"));
    }

    @Test
    void aceitaDadosVariados() throws Exception {
        var mapper = JsonMapper.builder().build();
        var sorteio = new java.util.Random(42);
        var lista = new java.util.ArrayList<JsonNode>();
        var entradas = java.math.BigDecimal.ZERO;
        for (int i = 0; i < 500; i++) {
            boolean entrada = sorteio.nextBoolean();
            var valor = java.math.BigDecimal.valueOf(sorteio.nextInt(10_000_000), 2);
            boolean efetivada = sorteio.nextInt(5) > 0;
            if (entrada && efetivada) entradas = entradas.add(valor);
            var no = mapper.createObjectNode()
                    .put("id", "t" + i)
                    .put("type", entrada ? "CREDIT" : "DEBIT")
                    .put("status", efetivada ? "POSTED" : "PENDING")
                    .put("amount", entrada ? valor : valor.negate())
                    .put("currencyCode", "BRL")
                    .put("date", java.time.Instant.parse("2026-01-01T12:00:00Z")
                            .plusSeconds(sorteio.nextInt(30_000_000)).toString());
            if (sorteio.nextBoolean()) no.put("description", "Compra ção #" + i + " " + "x".repeat(sorteio.nextInt(600)));
            if (sorteio.nextBoolean()) no.putObject("paymentData").put("paymentMethod", "PIX")
                    .putObject("payer").put("name", "Pessoa " + i);
            lista.add(no);
        }
        var r = importacao.importar("conta1", lista);
        assertEquals(500, r.novas());
        assertTrue(r.rejeitadas().isEmpty());
        assertEquals(0, entradas.compareTo(jdbc.queryForObject(
                "SELECT sum(valor) FROM transacoes WHERE tipo = 'ENTRADA' AND status = 'EFETIVADA'",
                java.math.BigDecimal.class)));
    }

    @Test
    void umaTransacaoRuimNaoDerrubaAsOutras() throws Exception {
        var mapper = JsonMapper.builder().build();
        var lista = new java.util.ArrayList<JsonNode>(tx("boa", "CREDIT", "10", "POSTED", null));
        lista.add(mapper.readTree("{\"id\":\"sem-valor\",\"currencyCode\":\"BRL\"}"));
        lista.add(mapper.readTree("""
                {"id":"data-ruim","date":"ontem","type":"DEBIT","status":"POSTED","amount":1,"currencyCode":"BRL"}
                """));
        var r = importacao.importar("conta1", lista);
        assertEquals(1, r.novas());
        assertEquals(2, r.rejeitadas().size());
    }

    @Test
    void sincronizaBuscandoNaPluggyEGuardando() throws Exception {
        Mockito.when(conexoes.buscarConexao())
                .thenReturn(java.util.Optional.of(ConexaoBancaria.builder().itemId("item1").build()));
        var conta = new PluggyAccountResponse("conta1", "BANK", null, null, null, null, null, "item1", null, "BRL");
        Mockito.when(contasPluggy.buscarContas("item1"))
                .thenReturn(new PluggyAccountsResponse(1, 1, 1, List.of(conta)));
        Mockito.when(transacoesPluggy.buscarTransacoesOriginais("conta1"))
                .thenReturn(tx("a", "CREDIT", "50", "POSTED", null));

        mvc.perform(post("/api/financeiro/sincronizacao").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.novas").value(1));
        assertEquals(1, contar("transacoes"));
    }

    private int contar(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela, Integer.class);
    }
}
