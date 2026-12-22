package br.com.calabotics.pontoliga.repository;

import br.com.calabotics.pontoliga.entity.ContaBancaria;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaBancariaRepository extends JpaRepository<ContaBancaria, Long> {
    Optional<ContaBancaria> findByPluggyAccountId(String pluggyAccountId);
}
