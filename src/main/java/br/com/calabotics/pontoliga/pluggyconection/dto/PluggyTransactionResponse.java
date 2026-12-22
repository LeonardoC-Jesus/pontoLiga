package br.com.calabotics.pontoliga.pluggyconection.dto;

import java.math.BigDecimal;

public record PluggyTransactionResponse(
        String id,
        String description,
        String descriptionRaw,
        String currencyCode,
        BigDecimal amount,
        String date,
        BigDecimal balance,
        String category,
        String accountId,
        String type,
        String status,
        String providerId,
        String providerCode
) {}