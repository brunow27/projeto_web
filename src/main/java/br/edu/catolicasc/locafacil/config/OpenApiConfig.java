package br.edu.catolicasc.locafacil.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Metadados da documentação OpenAPI exibida em /swagger-ui.html (RNF10). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI locaFacilOpenApi() {
        return new OpenAPI().info(new Info()
                .title("LocaFácil API")
                .version("1.0.0")
                .description("API REST do sistema de gestão de aluguel de veículos LocaFácil — "
                        + "Programação Web, Católica de Santa Catarina.")
                .contact(new Contact().name("Equipe LocaFácil").url("https://github.com/brunow27/projeto_web")));
    }
}
