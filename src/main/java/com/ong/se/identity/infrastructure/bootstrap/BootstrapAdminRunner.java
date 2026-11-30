package com.ong.se.identity.infrastructure.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Execute le bootstrap admin une seule fois lorsque
 * {@code app.bootstrap.enabled=true}. Le runner ne journalise jamais l'email,
 * le mot de passe ni le hash.
 */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap", name = "enabled", havingValue = "true")
public class BootstrapAdminRunner implements ApplicationRunner {

	private static final Logger LOGGER = LoggerFactory.getLogger(BootstrapAdminRunner.class);

	private final BootstrapAdminService bootstrapAdminService;

	public BootstrapAdminRunner(BootstrapAdminService bootstrapAdminService) {
		this.bootstrapAdminService = bootstrapAdminService;
	}

	@Override
	public void run(ApplicationArguments args) {
		boolean created = bootstrapAdminService.bootstrap();
		if (created) {
			LOGGER.info("Bootstrap: compte administrateur cree avec mot de passe temporaire.");
		}
		else {
			LOGGER.info("Bootstrap: compte administrateur deja present, aucune action.");
		}
	}
}
