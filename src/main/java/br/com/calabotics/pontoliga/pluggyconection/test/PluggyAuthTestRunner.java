package br.com.calabotics.pontoliga.pluggyconection.test;

import br.com.calabotics.pontoliga.pluggyconection.service.PluggyAuthService;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyConnectService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PluggyAuthTestRunner implements CommandLineRunner {
    private final PluggyAuthService service;
    private final PluggyConnectService connectService;

    @Override
    public void run(String... args) {
        service.obterApiKey();
        System.out.println("Autenticação com a Pluggy realizada com sucesso!");

        connectService.gerarConnectToken();
        System.out.println("Connect Token gerado com sucesso!");
    }
}
