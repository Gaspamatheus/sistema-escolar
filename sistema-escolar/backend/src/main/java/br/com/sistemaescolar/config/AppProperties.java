package br.com.sistemaescolar.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String timezone = "America/Sao_Paulo";
    private final Jwt jwt = new Jwt();
    private final Upload upload = new Upload();
    private final Cors cors = new Cors();
    private final Admin admin = new Admin();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expiracaoMinutos = 480;
    }

    @Getter
    @Setter
    public static class Upload {
        private String diretorio = "./uploads";
        private long tamanhoMaximoBytes = 10 * 1024 * 1024;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> origensPermitidas = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Admin {
        private String login = "admin";
        private String senhaInicial;
        private String nome = "Administrador do Sistema";
    }
}
