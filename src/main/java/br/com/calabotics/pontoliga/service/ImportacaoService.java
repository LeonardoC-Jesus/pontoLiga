package br.com.calabotics.pontoliga.service;

import br.com.calabotics.pontoliga.config.Fuso;
import br.com.calabotics.pontoliga.entity.ContaBancaria;
import br.com.calabotics.pontoliga.entity.Transacao;
import br.com.calabotics.pontoliga.entity.TransacaoOriginal;
import br.com.calabotics.pontoliga.repository.ContaBancariaRepository;
import br.com.calabotics.pontoliga.repository.TransacaoOriginalRepository;
import br.com.calabotics.pontoliga.repository.TransacaoRepository;
import tools.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contrato com o modulo de integracao (Pluggy). */
@Service
public class ImportacaoService {
    /** rejeitadas: "id: motivo" das transacoes que nao puderam ser lidas. */
    public record Resultado(int novas, int atualizadas, int inalteradas, List<String> rejeitadas) {}

    private static final Logger log = LoggerFactory.getLogger(ImportacaoService.class);

    private final ContaBancariaRepository contas;
    private final TransacaoRepository transacoes;
    private final TransacaoOriginalRepository originais;

    public ImportacaoService(ContaBancariaRepository contas, TransacaoRepository transacoes,
                      TransacaoOriginalRepository originais) {
        this.contas = contas;
        this.transacoes = transacoes;
        this.originais = originais;
    }

    /**
     * @param accountId id da conta na Pluggy
     * @param results   o array "results" de uma pagina de GET /v2/transactions, sem modificacoes
     */
    @Transactional
    public Resultado importar(String accountId, List<JsonNode> results) {
        ContaBancaria conta = contas.findByPluggyAccountId(accountId)
                .orElseGet(() -> contas.save(new ContaBancaria(accountId)));
        int novas = 0, atualizadas = 0, inalteradas = 0;

        List<String> rejeitadas = new ArrayList<>();
        for (JsonNode json : results) {
            Transacao dados;
            try {
                dados = converter(json);
            } catch (IllegalArgumentException | DateTimeException e) {
                String motivo = json.path("id").asString("sem id") + ": " + e.getMessage();
                log.warn("Transacao rejeitada: {}", motivo);
                rejeitadas.add(motivo);
                continue;
            }
            Transacao t = transacoes.findByPluggyId(dados.getPluggyId())
                    .or(() -> daConexaoAnterior(conta, dados))
                    .orElse(null);
            boolean nova = t == null;
            if (nova) t = new Transacao();

            String payload = json.toString();
            boolean mudou = nova || t.getRemovidaEm() != null
                    || originais.findFirstByTransacaoOrderByIdDesc(t)
                            .map(o -> !o.getPayload().equals(payload)).orElse(true);
            if (!mudou) {
                inalteradas++;
                continue;
            }
            copiar(dados, t);
            t.setConta(conta);
            t = transacoes.save(t);
            originais.save(new TransacaoOriginal(t, payload));
            if (nova) novas++; else atualizadas++;
        }
        return new Resultado(novas, atualizadas, inalteradas, rejeitadas);
    }

    /** Para o evento transactions/deleted: marca como removida, sem apagar. */
    @Transactional
    public void remover(List<String> pluggyIds) {
        pluggyIds.forEach(id -> transacoes.findByPluggyId(id).ifPresent(t -> {
            if (t.getRemovidaEm() == null) t.setRemovidaEm(Instant.now());
        }));
    }

    private java.util.Optional<Transacao> daConexaoAnterior(ContaBancaria conta, Transacao d) {
        if (d.getProviderId() != null) {
            return transacoes.findFirstByContaNotAndProviderIdAndTipoAndValorAndRemovidaEmIsNull(
                    conta, d.getProviderId(), d.getTipo(), d.getValor());
        }
        return transacoes.findFirstByContaNotAndDataHoraAndTipoAndValorAndDescricaoOriginalAndRemovidaEmIsNull(
                conta, d.getDataHora(), d.getTipo(), d.getValor(), d.getDescricaoOriginal());
    }

    private static Transacao converter(JsonNode j) {
        Transacao t = new Transacao();
        t.setPluggyId(obrigatorio(j, "id"));
        t.setProviderId(texto(j, "providerId"));
        t.setDataHora(Instant.parse(obrigatorio(j, "date")));
        t.setData(dataLocal(t.getDataHora()));
        t.setValor(valorEmReais(j));
        t.setTipo(switch (obrigatorio(j, "type")) {
            case "CREDIT" -> Transacao.Tipo.ENTRADA;
            case "DEBIT" -> Transacao.Tipo.SAIDA;
            default -> throw new IllegalArgumentException("type desconhecido: " + j.get("type"));
        });
        t.setStatus(switch (obrigatorio(j, "status")) {
            case "POSTED" -> Transacao.Status.EFETIVADA;
            case "PENDING" -> Transacao.Status.PENDENTE;
            default -> throw new IllegalArgumentException("status desconhecido: " + j.get("status"));
        });
        t.setDescricao(Objects.requireNonNullElse(texto(j, "description"), "Sem descrição")
                .strip().replaceAll("\\s+", " "));
        t.setDescricaoOriginal(texto(j, "descriptionRaw"));
        t.setCategoria(texto(j, "category"));
        JsonNode p = j.path("paymentData");
        t.setMetodoPagamento(texto(p, "paymentMethod"));
        t.setPagador(texto(p.path("payer"), "name"));
        t.setRecebedor(texto(p.path("receiver"), "name"));
        return t;
    }

    private static void copiar(Transacao de, Transacao para) {
        para.setPluggyId(de.getPluggyId());
        para.setProviderId(de.getProviderId());
        para.setData(de.getData());
        para.setDataHora(de.getDataHora());
        para.setValor(de.getValor());
        para.setTipo(de.getTipo());
        para.setStatus(de.getStatus());
        para.setDescricao(de.getDescricao());
        para.setDescricaoOriginal(de.getDescricaoOriginal());
        para.setCategoria(de.getCategoria());
        para.setMetodoPagamento(de.getMetodoPagamento());
        para.setPagador(de.getPagador());
        para.setRecebedor(de.getRecebedor());
        para.setRemovidaEm(null);
    }

    /** Meia-noite UTC em ponto e tratada como "so a data"; senao converte para o fuso local. */
    private static LocalDate dataLocal(Instant i) {
        boolean soData = i.atOffset(ZoneOffset.UTC).toLocalTime().equals(LocalTime.MIDNIGHT);
        return LocalDate.ofInstant(i, soData ? ZoneOffset.UTC : Fuso.BAHIA);
    }

    private static BigDecimal valorEmReais(JsonNode j) {
        boolean real = "BRL".equals(obrigatorio(j, "currencyCode"));
        JsonNode v = j.path(real ? "amount" : "amountInAccountCurrency");
        if (!v.isNumber()) throw new IllegalArgumentException("valor ausente na transacao " + j.get("id"));
        return v.decimalValue().abs().setScale(2, RoundingMode.HALF_EVEN);
    }

    private static String texto(JsonNode j, String campo) {
        JsonNode v = j.path(campo);
        return v.isString() && !v.asString().isBlank() ? v.asString() : null;
    }

    private static String obrigatorio(JsonNode j, String campo) {
        String v = texto(j, campo);
        if (v == null) throw new IllegalArgumentException("campo obrigatorio ausente: " + campo);
        return v;
    }
}
