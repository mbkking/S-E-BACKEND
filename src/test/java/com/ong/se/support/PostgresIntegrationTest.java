package com.ong.se.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base des tests d'intégration : un unique PostgreSQL réel est démarré pour la
 * JVM de test et partagé par toutes les classes. Cela évite qu'un conteneur
 * {@code @Container} soit arrêté entre deux classes tout en gardant Flyway et
 * la validation du schéma JPA actifs.
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class PostgresIntegrationTest {

	private static final PostgreSQLContainer POSTGRES =
			new PostgreSQLContainer("postgres:18.4-alpine");

	static {
		POSTGRES.start();
	}

	@DynamicPropertySource
	static void datasourceProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
	}
}
