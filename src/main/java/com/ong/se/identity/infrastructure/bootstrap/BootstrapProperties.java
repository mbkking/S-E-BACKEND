package com.ong.se.identity.infrastructure.bootstrap;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration du bootstrap initial. Desactive par defaut ; en production,
 * fournir les valeurs par variables d'environnement ou gestionnaire de secrets.
 * Le mot de passe n'est jamais journalise.
 */
@ConfigurationProperties(prefix = "app.bootstrap")
public class BootstrapProperties {

	private boolean enabled;

	private String organizationCode = "ONG";

	private String organizationName = "Organisation";

	private String adminEmail;

	private String adminPassword;

	private String adminFirstName = "Admin";

	private String adminLastName = "Socle";

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getOrganizationCode() {
		return organizationCode;
	}

	public void setOrganizationCode(String organizationCode) {
		this.organizationCode = organizationCode;
	}

	public String getOrganizationName() {
		return organizationName;
	}

	public void setOrganizationName(String organizationName) {
		this.organizationName = organizationName;
	}

	public String getAdminEmail() {
		return adminEmail;
	}

	public void setAdminEmail(String adminEmail) {
		this.adminEmail = adminEmail;
	}

	public String getAdminPassword() {
		return adminPassword;
	}

	public void setAdminPassword(String adminPassword) {
		this.adminPassword = adminPassword;
	}

	public String getAdminFirstName() {
		return adminFirstName;
	}

	public void setAdminFirstName(String adminFirstName) {
		this.adminFirstName = adminFirstName;
	}

	public String getAdminLastName() {
		return adminLastName;
	}

	public void setAdminLastName(String adminLastName) {
		this.adminLastName = adminLastName;
	}
}
