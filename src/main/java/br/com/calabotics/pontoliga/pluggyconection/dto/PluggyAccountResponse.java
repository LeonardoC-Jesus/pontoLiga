package br.com.calabotics.pontoliga.pluggyconection.dto;

import java.math.BigDecimal;

public record PluggyAccountResponse(
        String id,
        String type,
        String subtype,
        String number,
        String name,
        String marketingName,
        BigDecimal balance,
        String itemId,
        String owner,
        String currencyCode
) {}
