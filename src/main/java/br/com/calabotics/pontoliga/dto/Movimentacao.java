package br.com.calabotics.pontoliga.dto;

import br.com.calabotics.pontoliga.entity.Transacao;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record Movimentacao(Long id, LocalDate data, Instant dataHora, BigDecimal valor, Transacao.Tipo tipo,
                           Transacao.Status status, String descricao, String categoria, String metodoPagamento,
                           String pagador, String recebedor) {
    public static Movimentacao de(Transacao t) {
        return new Movimentacao(t.getId(), t.getData(), t.getDataHora(), t.getValor(), t.getTipo(), t.getStatus(),
                t.getDescricao(), t.getCategoria(), t.getMetodoPagamento(), t.getPagador(), t.getRecebedor());
    }
}
