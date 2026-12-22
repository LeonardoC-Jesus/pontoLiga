package br.com.calabotics.pontoliga.dto;

import java.math.BigDecimal;

/** resultado = entradas - saidas do periodo. NAO e o saldo da conta. */
public record ResumoFinanceiro(BigDecimal entradas, BigDecimal saidas, BigDecimal resultado,
                               BigDecimal entradasPendentes, BigDecimal saidasPendentes, long quantidade) {}
