package br.com.calabotics.pontoliga.dto;

import java.util.List;

public record PaginaMovimentacoes(List<Movimentacao> itens, int pagina, int tamanho, long total, int totalPaginas) {}
