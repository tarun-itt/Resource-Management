package com.prm.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI (Swagger) configuration.
 *
 * Swagger UI: http://localhost:8080/swagger-ui.html
 * OpenAPI JSON: http://localhost:8080/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI prmOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("PRM Tool — REST API")
                        .description(
                                "Project Resource Management REST API.\n\n" +
                                "**Authentication:** All endpoints except `POST /api/auth/login` " +
                                "require a Bearer JWT token. Click **Authorize** and enter: `<your token>`.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("PRM Team")))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste the JWT token returned by POST /api/auth/login")));
    }
}
