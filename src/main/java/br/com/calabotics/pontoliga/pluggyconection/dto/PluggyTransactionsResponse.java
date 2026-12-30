package br.com.calabotics.pontoliga.pluggyconection.dto;

import java.util.List;

public record PluggyTransactionsResponse(
        List<PluggyTransactionResponse> results,
        String next
) {}
