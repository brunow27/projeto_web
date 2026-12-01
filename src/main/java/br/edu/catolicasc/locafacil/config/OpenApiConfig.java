package br.edu.catolicasc.locafacil.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI locaFacilOpenApi() {
        final String esquema = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("LocaFácil API")
                        .version("1.1.0")
                        .description("API REST de gestão de aluguel de veículos. "
                                + "Faça login em POST /auth/login e informe o token JWT no botão Authorize.")
                        .contact(new Contact().name("Equipe LocaFácil")
                                .url("https://github.com/brunow27/projeto_web")))
                .components(new Components().addSecuritySchemes(esquema,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(esquema));
    }
}
