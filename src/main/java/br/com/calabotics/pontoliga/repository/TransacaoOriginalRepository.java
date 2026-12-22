package br.com.calabotics.pontoliga.repository;

import br.com.calabotics.pontoliga.entity.Transacao;
import br.com.calabotics.pontoliga.entity.TransacaoOriginal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransacaoOriginalRepository extends JpaRepository<TransacaoOriginal, Long> {
    Optional<TransacaoOriginal> findFirstByTransacaoOrderByIdDesc(Transacao transacao);
}
