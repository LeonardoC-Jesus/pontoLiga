package br.com.calabotics.pontoliga.service;

import br.com.calabotics.pontoliga.dto.Movimentacao;
import br.com.calabotics.pontoliga.dto.PaginaMovimentacoes;
import br.com.calabotics.pontoliga.dto.ResumoFinanceiro;
import br.com.calabotics.pontoliga.entity.Transacao.Status;
import br.com.calabotics.pontoliga.entity.Transacao.Tipo;
import br.com.calabotics.pontoliga.exception.RecursoNaoEncontradoException;
import br.com.calabotics.pontoliga.exception.RequisicaoInvalidaException;
import br.com.calabotics.pontoliga.repository.TotalTransacoes;
import br.com.calabotics.pontoliga.repository.TransacaoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultaService {

    private static final LocalDate INICIO = LocalDate.of(1900, 1, 1);
    private static final LocalDate FIM = LocalDate.of(9999, 12, 31);

    private final TransacaoRepository transacoes;

    public ConsultaService(TransacaoRepository transacoes) {
        this.transacoes = transacoes;
    }

    public PaginaMovimentacoes listar(Tipo tipo, LocalDate de, LocalDate ate, int pagina, int tamanho) {
        validar(de, ate);
        if (pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw invalido("pagina deve ser >= 0 e tamanho entre 1 e 100");
        }
        var page = transacoes.findByTipoInAndDataBetweenAndRemovidaEmIsNull(
                tipo == null ? List.of(Tipo.values()) : List.of(tipo),
                de == null ? INICIO : de, ate == null ? FIM : ate,
                PageRequest.of(pagina, tamanho, Sort.by(Sort.Direction.DESC, "dataHora", "id")));
        return new PaginaMovimentacoes(page.map(Movimentacao::de).getContent(), pagina, tamanho,
                page.getTotalElements(), page.getTotalPages());
    }

    public Movimentacao detalhar(Long id) {
        return transacoes.findByIdAndRemovidaEmIsNull(id).map(Movimentacao::de)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Movimentação não encontrada."));
    }

    public ResumoFinanceiro resumir(LocalDate de, LocalDate ate) {
        validar(de, ate);
        var totais = transacoes.totais(de == null ? INICIO : de, ate == null ? FIM : ate);
        BigDecimal entradas = soma(totais, Tipo.ENTRADA, Status.EFETIVADA);
        BigDecimal saidas = soma(totais, Tipo.SAIDA, Status.EFETIVADA);
        return new ResumoFinanceiro(entradas, saidas, entradas.subtract(saidas),
                soma(totais, Tipo.ENTRADA, Status.PENDENTE), soma(totais, Tipo.SAIDA, Status.PENDENTE),
                totais.stream().mapToLong(TotalTransacoes::quantidade).sum());
    }

    private static BigDecimal soma(List<TotalTransacoes> totais, Tipo tipo, Status status) {
        return totais.stream().filter(t -> t.tipo() == tipo && t.status() == status)
                .map(TotalTransacoes::soma)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    private static void validar(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && de.isAfter(ate)) throw invalido("'de' deve ser anterior a 'ate'");
    }

    private static RequisicaoInvalidaException invalido(String msg) {
        return new RequisicaoInvalidaException(msg);
    }
}
