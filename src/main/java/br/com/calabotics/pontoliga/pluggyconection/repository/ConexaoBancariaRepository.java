package br.com.calabotics.pontoliga.pluggyconection.repository;

import br.com.calabotics.pontoliga.pluggyconection.entity.ConexaoBancaria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConexaoBancariaRepository extends JpaRepository<ConexaoBancaria, Long> {
}
