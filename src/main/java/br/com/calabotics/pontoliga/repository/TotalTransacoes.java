package br.com.calabotics.pontoliga.repository;

import br.com.calabotics.pontoliga.entity.Transacao;
import java.math.BigDecimal;

public record TotalTransacoes(Transacao.Tipo tipo, Transacao.Status status, BigDecimal soma, long quantidade) {}
