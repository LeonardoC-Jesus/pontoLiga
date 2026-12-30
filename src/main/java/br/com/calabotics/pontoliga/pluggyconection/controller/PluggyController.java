package br.com.calabotics.pontoliga.pluggyconection.controller;

import br.com.calabotics.pontoliga.pluggyconection.dto.ConnectTokenResponse;
import br.com.calabotics.pontoliga.pluggyconection.service.PluggyConnectService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/pluggy")
public class PluggyController {

    private final PluggyConnectService connectService;

    @PostMapping("/connect-token")
    public ConnectTokenResponse gerarConnectToken() {
        String token = connectService.gerarConnectToken();
        return new ConnectTokenResponse(token);
    }


}
