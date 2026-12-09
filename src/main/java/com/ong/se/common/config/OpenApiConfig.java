// Classe Java OpenApiConfig du backend S&E.
package com.ong.se.common.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

@Configuration
public class OpenApiConfig {

	private static final Set<String> PUBLIC_OPERATIONS = Set.of("health", "login", "refresh", "forgotPassword",
			"resetPassword");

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

	@Bean
	public OpenApiCustomizer bearerSecurityForAuthenticatedOperations() {
		return openApi -> {
			if (openApi.getPaths() == null) {
				return;
			}
			openApi.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
				if (operation.getSecurity() != null && !operation.getSecurity().isEmpty()) {
					return;
				}

				if (PUBLIC_OPERATIONS.contains(String.valueOf(operation.getOperationId()))) {
					operation.setSecurity(new ArrayList<>(List.of()));
					return;
				}
				operation.setSecurity(new ArrayList<>(List.of(new SecurityRequirement().addList("bearerAuth"))));
			}));
		};
	}

	/**
	 * Documente la pagination commune a tous les endpoints qui l'exposent :
	 * page base 0, taille par defaut 20 et plafonnee a 100, tri
	 * {@code champ,direction}.
	 */
	@Bean
	public OperationCustomizer paginationDocumentationCustomizer() {
		return (operation, handlerMethod) -> {
			if (operation.getParameters() == null) {
				return operation;
			}
			for (Parameter parameter : operation.getParameters()) {
				switch (parameter.getName()) {
					case "page" -> parameter.setDescription("Numéro de page, base 0 (défaut 0).");
					case "size" -> parameter.setDescription(
							"Taille de page entre 1 et 100 (défaut 20). Une valeur supérieure à 100 est refusée.");
					case "sort" -> parameter.setDescription(
							"Tri au format 'champ,direction' avec direction asc ou desc (ex. 'createdAt,desc').");
					default -> {
					}
				}
			}
			return operation;
		};
	}
}
