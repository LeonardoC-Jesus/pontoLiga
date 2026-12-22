package br.com.calabotics.pontoliga.pluggyconection.dto;

public record PluggyAuthRequest (
        String clientId,
        String clientSecret
) {}