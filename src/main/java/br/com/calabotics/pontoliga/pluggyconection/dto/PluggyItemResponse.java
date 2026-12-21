package br.com.calabotics.pontoliga.pluggyconection.dto;

public record PluggyItemResponse(
        String id,
        String status,
        Connector connector
) {
    public record Connector(String name) {
    }
}
