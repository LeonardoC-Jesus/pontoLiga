package br.com.calabotics.pontoliga;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.calabotics.pontoliga.service.ImportacaoService;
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
        "app.admin.password=senha-somente-para-testes"
})
class FinanceiroTest {
    @Autowired ImportacaoService importacao;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;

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

    private int contar(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela, Integer.class);
    }
}
