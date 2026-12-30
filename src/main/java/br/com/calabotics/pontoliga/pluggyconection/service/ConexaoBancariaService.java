package br.com.calabotics.pontoliga.pluggyconection.service;

import br.com.calabotics.pontoliga.pluggyconection.entity.ConexaoBancaria;
import br.com.calabotics.pontoliga.pluggyconection.repository.ConexaoBancariaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ConexaoBancariaService {

    private final ConexaoBancariaRepository repository;

    public ConexaoBancaria salvar(ConexaoBancaria conexao) {

        Optional<ConexaoBancaria> existente = buscarConexao();

        if (existente.isPresent()) {
            throw new IllegalStateException( "Já existe uma conexão bancária no sistema");
        }

        return repository.save(conexao);
    }

    public Optional<ConexaoBancaria> buscarConexao() {
        return repository.findAll()
                .stream()
                .findFirst();
    }
}
