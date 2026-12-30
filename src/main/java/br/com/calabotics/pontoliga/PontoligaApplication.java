package br.com.calabotics.pontoliga;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PontoligaApplication {

    public static void main(String[] args) {
        SpringApplication.run(PontoligaApplication.class, args);
    }
}
