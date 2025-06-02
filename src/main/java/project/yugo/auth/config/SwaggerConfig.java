package project.yugo.auth.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {
    @Bean
    public OpenAPI yugoOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("Yugo Auth API")
                        .description("Authentication service for Yugo Transportation")
                        .version("v1.0")
                        .license(new License().name("Apache 2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("Yugo Documentation")
                        .url("https://yugo.docs"));
    }
}