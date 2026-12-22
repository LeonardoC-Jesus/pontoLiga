package br.com.calabotics.pontoliga.controller;

import br.com.calabotics.pontoliga.dto.Movimentacao;
import br.com.calabotics.pontoliga.dto.PaginaMovimentacoes;
import br.com.calabotics.pontoliga.dto.ResumoFinanceiro;
import br.com.calabotics.pontoliga.entity.Transacao;
import br.com.calabotics.pontoliga.service.ConsultaService;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;

/** Somente GET: nao existe forma de alterar dados financeiros pela API. */
@RestController
@RequestMapping("/api/financeiro")
public class FinanceiroController {
    private final ConsultaService consulta;

    public FinanceiroController(ConsultaService consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/movimentacoes")
    PaginaMovimentacoes movimentacoes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                         @RequestParam(defaultValue = "0") int pagina,
                         @RequestParam(defaultValue = "20") int tamanho) {
        return consulta.listar(null, de, ate, pagina, tamanho);
    }

    @GetMapping("/entradas")
    PaginaMovimentacoes entradas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                    @RequestParam(defaultValue = "0") int pagina,
                    @RequestParam(defaultValue = "20") int tamanho) {
        return consulta.listar(Transacao.Tipo.ENTRADA, de, ate, pagina, tamanho);
    }

    @GetMapping("/saidas")
    PaginaMovimentacoes saidas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
                  @RequestParam(defaultValue = "0") int pagina,
                  @RequestParam(defaultValue = "20") int tamanho) {
        return consulta.listar(Transacao.Tipo.SAIDA, de, ate, pagina, tamanho);
    }

    @GetMapping("/movimentacoes/{id}")
    Movimentacao detalhe(@PathVariable Long id) {
        return consulta.detalhar(id);
    }

    @GetMapping("/resumo")
    ResumoFinanceiro resumo(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return consulta.resumir(de, ate);
    }
}
