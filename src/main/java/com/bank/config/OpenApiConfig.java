package com.bank.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Digital Bank API",
                version = "1.0.0",
                description = "API simplificada para cadastro de contas, transferencias e consulta de movimentacoes."
        )
)
public class OpenApiConfig {
}
