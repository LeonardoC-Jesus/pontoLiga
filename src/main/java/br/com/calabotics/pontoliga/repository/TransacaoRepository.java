package br.com.calabotics.pontoliga.repository;

import br.com.calabotics.pontoliga.entity.ContaBancaria;
import br.com.calabotics.pontoliga.entity.Transacao;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    Optional<Transacao> findByPluggyId(String pluggyId);

    Optional<Transacao> findByIdAndRemovidaEmIsNull(Long id);

    Page<Transacao> findByTipoInAndDataBetweenAndRemovidaEmIsNull(
            Collection<Transacao.Tipo> tipos, LocalDate de, LocalDate ate, Pageable pageable);

    // Usadas apenas na reconexao (conta nova na Pluggy, mesmas movimentacoes)
    Optional<Transacao> findFirstByContaNotAndProviderIdAndTipoAndValorAndRemovidaEmIsNull(
            ContaBancaria conta, String providerId, Transacao.Tipo tipo, BigDecimal valor);

    Optional<Transacao> findFirstByContaNotAndDataHoraAndTipoAndValorAndDescricaoOriginalAndRemovidaEmIsNull(
            ContaBancaria conta, java.time.Instant dataHora, Transacao.Tipo tipo, BigDecimal valor,
            String descricaoOriginal);

    @Query("""
            select new br.com.calabotics.pontoliga.repository.TotalTransacoes(
                t.tipo, t.status, sum(t.valor), count(t))
            from Transacao t
            where t.removidaEm is null and t.data between :de and :ate
            group by t.tipo, t.status
            """)
    List<TotalTransacoes> totais(LocalDate de, LocalDate ate);
}
