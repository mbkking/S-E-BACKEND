package com.ong.se.common.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springdoc.core.customizers.OpenApiCustomizer;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

/**
 * Documentation OpenAPI du socle (N-09).
 *
 * <p>Le document ne porte pas de sécurité globale : une exigence explicite
 * {@code bearerAuth} est posée sur <strong>chaque</strong> opération qui n'est
 * pas déclarée publique, et une exigence vide ({@code "security": []}) sur les
 * opérations publiques. Ce choix évite l'écueil inverse (une exigence globale
 * que springdoc ne sait pas annuler proprement) et garantit que tout nouvel
 * endpoint est sécurisé dans la documentation tant qu'il n'est pas ajouté à la
 * liste blanche.</p>
 */
@Configuration
public class OpenApiConfig {

	/** Opérations explicitement sans authentification (contrat du catalogue). */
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

	/**
	 * Pose {@code bearerAuth} sur toute opération non publique. Les annotations
	 * {@code security = {}} des contrôleurs restent lisibles dans le code et sont
	 * conservées telles quelles.
	 */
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
				// Un identifiant absent n'est jamais considéré comme public :
				// la documentation sécurise par défaut.
				if (PUBLIC_OPERATIONS.contains(String.valueOf(operation.getOperationId()))) {
					operation.setSecurity(new ArrayList<>(List.of()));
					return;
				}
				operation.setSecurity(new ArrayList<>(List.of(new SecurityRequirement().addList("bearerAuth"))));
			}));
		};
	}
}
