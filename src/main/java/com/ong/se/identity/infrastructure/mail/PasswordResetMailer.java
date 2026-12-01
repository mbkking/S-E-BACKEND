// Classe Java PasswordResetMailer du backend S&E.
package com.ong.se.identity.infrastructure.mail;

public interface PasswordResetMailer {

	boolean isSendable();

	void sendResetLink(String toEmail, String rawToken);
}
