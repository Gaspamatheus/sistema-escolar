package br.com.sistemaescolar;

import br.com.sistemaescolar.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class SistemaEscolarApplication {

    public static void main(String[] args) {
        String tz = System.getenv().getOrDefault("APP_TIMEZONE", "America/Sao_Paulo");
        TimeZone.setDefault(TimeZone.getTimeZone(tz));
        SpringApplication.run(SistemaEscolarApplication.class, args);
    }
}
