package br.com.calabotics.pontoliga.pluggyconection.dto;

import java.util.List;

public record PluggyAccountsResponse(
        int page,
        int total,
        int totalPages,
        List<PluggyAccountResponse> results
) {}
