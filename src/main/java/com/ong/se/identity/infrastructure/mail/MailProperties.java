// Classe Java MailProperties du backend S&E.
package com.ong.se.identity.infrastructure.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {

	private boolean enabled = false;

	private String host = "";

	private int port = 587;

	private String username = "";

	private String password = "";

	private String from = "";

	private String resetBaseUrl = "";

	public boolean isSendable() {
		return enabled && host != null && !host.isBlank() && resetBaseUrl != null && !resetBaseUrl.isBlank();
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getHost() {
		return host;
	}

	public void setHost(String host) {
		this.host = host;
	}

	public int getPort() {
		return port;
	}

	public void setPort(int port) {
		this.port = port;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getFrom() {
		return from;
	}

	public void setFrom(String from) {
		this.from = from;
	}

	public String getResetBaseUrl() {
		return resetBaseUrl;
	}

	public void setResetBaseUrl(String resetBaseUrl) {
		this.resetBaseUrl = resetBaseUrl;
	}
}
