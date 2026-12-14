// Synchronisation periodique des connecteurs de collecte (M4, B43).
package com.ong.se.collection.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ong.se.collection.domain.ConnectorEntity;
import com.ong.se.collection.infrastructure.ConnectorRepository;

/**
 * Toutes les {@code app.connectors.sync-interval-ms} (30 minutes par defaut), synchronise les
 * connecteurs actifs en synchronisation automatique. Un connecteur en echec n'arrete pas les autres.
 */
@Component
public class ConnectorScheduler {

	private static final Logger log = LoggerFactory.getLogger(ConnectorScheduler.class);

	private final ConnectorRepository connectorRepository;
	private final ConnectorService connectorService;

	public ConnectorScheduler(ConnectorRepository connectorRepository, ConnectorService connectorService) {
		this.connectorRepository = connectorRepository;
		this.connectorService = connectorService;
	}

	@Scheduled(fixedDelayString = "${app.connectors.sync-interval-ms:1800000}",
			initialDelayString = "${app.connectors.sync-initial-delay-ms:300000}")
	public void syncAll() {
		for (ConnectorEntity connector : connectorRepository.findByActiveTrueAndAutoSyncTrue()) {
			try {
				connectorService.syncScheduled(connector.getId());
			} catch (RuntimeException e) {
				log.warn("Synchronisation du connecteur {} en echec : {}", connector.getId(), e.getMessage());
			}
		}
	}
}
