package com.ong.se.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI seOpenApi(@Value("${spring.application.name:S-E-backend}") String applicationName) {
		return new OpenAPI()
				.info(new Info()
						.title("API " + applicationName)
						.version("v1")
						.description("API du socle commun : authentification, RBAC, administration et audit."))
				.addServersItem(new Server().url("/").description("Serveur courant"))
				.components(new Components()
						.addSecuritySchemes("bearerAuth", new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")));
	}
}
